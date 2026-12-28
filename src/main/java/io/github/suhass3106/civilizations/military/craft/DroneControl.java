package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RemotePayloads.DroneExplode;
import io.github.suhass3106.civilizations.network.RemotePayloads.DroneReturn;
import io.github.suhass3106.civilizations.network.RemotePayloads.DroneState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.DroneFlight;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class DroneControl {
	public static final String DRONE_MODEL = "civilizations:drone";
	public static final Blast DRONE_BLAST = new Blast(2.0, 2.0, 20);
	private static final int PACKET_RATE = 5;
	private static final int SYNC_INTERVAL = 20;
	private static final double AT_START_DISTANCE = 1.0;

	private static final class Link {
		private final CraftBody body;
		private boolean returning;

		private Link(CraftBody body) {
			this.body = body;
		}
	}

	private static final PayloadGuard GUARD = new PayloadGuard(PACKET_RATE);
	private static final Map<UUID, Link> BY_PLAYER = new HashMap<>();
	private static final Map<Integer, UUID> BY_BODY = new HashMap<>();
	private static final Set<Integer> EXPLODE_ON_FALL = new HashSet<>();

	private DroneControl() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(DroneReturn.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (GUARD.allowRate(player.getUUID(), System.currentTimeMillis())) {
				toggleReturn(player);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(DroneExplode.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (GUARD.allowRate(player.getUUID(), System.currentTimeMillis())) {
				explode(player);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> unlink(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BY_PLAYER.clear();
			BY_BODY.clear();
			EXPLODE_ON_FALL.clear();
		});
	}

	public static boolean isDrone(CraftBody body) {
		return body != null && DRONE_MODEL.equals(body.shape().model());
	}

	public static boolean start(ServerPlayer player, CraftBody body) {
		if (player == null || !isDrone(body) || body.isRemoved() || !body.getPassengers().isEmpty()) {
			return false;
		}
		if (!CraftBodies.mayBoard(player, body)) {
			player.sendOverlayMessage(Component.translatable("civilizations.craft.not_yours"));
			return false;
		}
		if (BY_PLAYER.containsKey(player.getUUID())) {
			return false;
		}
		if (BY_BODY.containsKey(body.getId())) {
			return false;
		}
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Craft> found = body.craftId().flatMap(id -> Crew.craft(civ.state(), id));
		if (found.isPresent()) {
			Craft craft = found.get();
			if (craft.mission != null || body.isInTheAir()) {
				return false;
			}
			if (craft.charge <= 0) {
				return false;
			}
			if (craft.startPlace == null) {
				craft.startPlace = body.motion().position();
				civ.markDirty();
			}
		} else if (body.isInTheAir()) {
			return false;
		}
		if (!RemoteView.start(player, body)) {
			return false;
		}
		BY_PLAYER.put(player.getUUID(), new Link(body));
		BY_BODY.put(body.getId(), player.getUUID());
		found.ifPresent(craft -> sendState(player, body, craft, false));
		return true;
	}

	public static Optional<ServerPlayer> operator(CraftBody body) {
		if (body == null) {
			return Optional.empty();
		}
		UUID id = BY_BODY.get(body.getId());
		if (id == null || !(body.level() instanceof ServerLevel level)) {
			return Optional.empty();
		}
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
		if (player == null || RemoteView.eye(player).filter(eye -> eye == body).isEmpty()) {
			unlink(id);
			return Optional.empty();
		}
		return Optional.of(player);
	}

	public static Optional<CraftBody> bodyOf(ServerPlayer player) {
		if (player == null) {
			return Optional.empty();
		}
		Link link = BY_PLAYER.get(player.getUUID());
		if (link == null || link.body.isRemoved() || RemoteView.eye(player).filter(eye -> eye == link.body).isEmpty()) {
			unlink(player.getUUID());
			return Optional.empty();
		}
		return Optional.of(link.body);
	}

	public static boolean isReturning(ServerPlayer player) {
		Link link = player == null ? null : BY_PLAYER.get(player.getUUID());
		return link != null && link.returning;
	}

	public static boolean toggleReturn(ServerPlayer player) {
		Optional<CraftBody> body = bodyOf(player);
		if (body.isEmpty()) {
			return false;
		}
		Link link = BY_PLAYER.get(player.getUUID());
		if (link == null) {
			return false;
		}
		link.returning = !link.returning;
		CivServer civ = CivServer.get(player.level().getServer());
		body.get().craftId().flatMap(id -> Crew.craft(civ.state(), id))
			.ifPresent(craft -> sendState(player, body.get(), craft, link.returning));
		return true;
	}

	public static boolean explode(ServerPlayer player) {
		Optional<CraftBody> foundBody = bodyOf(player);
		if (foundBody.isEmpty()) {
			return false;
		}
		CraftBody body = foundBody.get();
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		Craft craft = body.craftId().flatMap(id -> Crew.craft(civ.state(), id)).orElse(null);
		detonate(level, civ, body, craft, player);
		return true;
	}

	static boolean tick(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		if (!isDrone(body)) {
			return false;
		}
		Optional<ServerPlayer> opOpt = operator(body);
		if (opOpt.isPresent()) {
			ServerPlayer op = opOpt.get();
			Link link = BY_PLAYER.get(op.getUUID());
			double distance = op.position().distanceTo(body.position());
			double signal = DroneLink.signal(distance);
			if (DroneLink.isLost(signal)) {
				unlink(op.getUUID());
				RemoteView.end(op, RemoteView.End.SIGNAL);
				EXPLODE_ON_FALL.add(body.getId());
				fallOrDetonate(level, civ, craft, body);
				return true;
			}
			boolean flies = body.isInTheAir() || body.motion().speed() > 0.05;
			boolean atStart = craft.startPlace != null
				&& body.motion().position().subtract(craft.startPlace).length() <= AT_START_DISTANCE;
			craft.charge = DroneLink.charge(craft.charge, flies, !flies && atStart);
			if (craft.charge <= 0) {
				unlink(op.getUUID());
				RemoteView.end(op, RemoteView.End.CHARGE);
				fallOrDetonate(level, civ, craft, body);
				return true;
			}
			if (link != null && link.returning && craft.startPlace != null) {
				CraftMotion next = DroneFlight.back(body.motion(), craft.startPlace, body.ground());
				body.moveTo(next);
				craft.motion = next;
				if (next.position().subtract(craft.startPlace).length() < 0.5 && next.speed() == 0) {
					link.returning = false;
					sendState(op, body, craft, false);
				}
			} else {
				craft.motion = body.motion();
			}
			craft.steered = true;
			craft.mission = null;
			if (level.getGameTime() % SYNC_INTERVAL == 0) {
				sendState(op, body, craft, link != null && link.returning);
			}
			civ.markDirty();
			return true;
		}
		craft.steered = false;
		if (craft.mission != null) {
			return false;
		}
		if (body.isInTheAir() || body.fliesEmpty() || EXPLODE_ON_FALL.contains(body.getId())) {
			fallOrDetonate(level, civ, craft, body);
			return true;
		}
		Vec3d place = body.motion().position();
		if (craft.startPlace == null || place.subtract(craft.startPlace).length() > AT_START_DISTANCE) {
			craft.startPlace = place;
			civ.markDirty();
		}
		if (craft.charge < DroneLink.FULL) {
			craft.charge = DroneLink.charge(craft.charge, false, true);
			civ.markDirty();
		}
		return true;
	}

	private static void fallOrDetonate(ServerLevel level, CivServer civ, Craft craft, CraftBody body) {
		if (!body.isInTheAir() && EXPLODE_ON_FALL.remove(body.getId())) {
			detonate(level, civ, body, craft, null);
			return;
		}
		CraftMotion before = body.motion();
		double impact = body.flyEmpty();
		if (!before.equals(body.motion())) {
			craft.motion = body.motion();
			civ.markDirty();
		}
		if ((impact > 0 || !body.isInTheAir()) && EXPLODE_ON_FALL.remove(body.getId())) {
			detonate(level, civ, body, craft, null);
			return;
		}
		Crash.into(level, civ, body, craft, impact);
	}

	private static void detonate(ServerLevel level, CivServer civ, CraftBody body, Craft craft, ServerPlayer shooter) {
		UUID opId = BY_BODY.remove(body.getId());
		if (opId != null) {
			BY_PLAYER.remove(opId);
			ServerPlayer op = level.getServer().getPlayerList().getPlayer(opId);
			if (op != null) {
				RemoteView.end(op, RemoteView.End.DESTROYED);
			}
		}
		EXPLODE_ON_FALL.remove(body.getId());
		if (shooter != null) {
			Blasts.explode(level, body.position(), DRONE_BLAST, shooter);
		} else if (craft != null) {
			Blasts.explode(level, body.position(), DRONE_BLAST, craft.kingdomId);
		} else {
			Blasts.explode(level, body.position(), DRONE_BLAST, Craft.NO_KINGDOM);
		}
		if (craft != null) {
			civ.state().military.crafts.remove(craft);
			civ.markDirty();
		}
		body.discard();
	}

	private static void unlink(UUID playerId) {
		Link removed = BY_PLAYER.remove(playerId);
		if (removed != null) {
			BY_BODY.remove(removed.body.getId());
		}
	}

	private static void sendState(ServerPlayer player, CraftBody body, Craft craft, boolean returning) {
		if (ServerPlayNetworking.canSend(player, DroneState.TYPE)) {
			ServerPlayNetworking.send(player,
				new DroneState(body.getId(), craft.charge, returning, craft.lightAmmunition));
		}
	}
}
