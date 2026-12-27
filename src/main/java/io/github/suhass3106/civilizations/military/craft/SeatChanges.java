package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.SeatPayloads.Kind;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatAnswer;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatAsk;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatList;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatMove;
import io.github.suhass3106.civilizations.network.SeatPayloads.SeatRow;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Human;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Nobody;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Npc;
import io.github.suhass3106.civilizations.sim.military.craft.SeatRequests;
import io.github.suhass3106.civilizations.sim.military.craft.SeatRequests.Request;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class SeatChanges {
	private static final PayloadGuard GUARD = new PayloadGuard();
	private static final SeatRequests REQUESTS = new SeatRequests();
	private static final Map<UUID, SeatList> LAST_SENT = new HashMap<>();
	private static final Map<UUID, Integer> SENT_COUNT = new HashMap<>();

	private SeatChanges() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(SeatMove.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				move(context.player(), payload.craft(), payload.seat());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SeatAnswer.TYPE, (payload, context) -> {
			if (GUARD.allowRate(context.player().getUUID(), System.currentTimeMillis())) {
				answer(context.player(), payload.yes());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> drop(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> reset());
	}

	public static boolean move(ServerPlayer player, int craftEntityId, int seatIndex) {
		Optional<CraftBody> craft = craftOf(player).filter(body -> body.getId() == craftEntityId);
		if (craft.isEmpty()) {
			return false;
		}
		CraftBody body = craft.get();
		ServerLevel level = player.level();
		CivServer civ = CivServer.get(level.getServer());
		SeatPlan plan = body.seats().plan(civ.state());
		Optional<String> targetSeat = resolveSeat(plan, player.getUUID(), seatIndex);
		if (targetSeat.isEmpty()) {
			return false;
		}
		SeatPlan.Change change = plan.move(player.getUUID(), targetSeat.get());
		return switch (change.kind()) {
			case REFUSED -> false;
			case MOVED, SWAPPED -> {
				if (player.getVehicle() instanceof DeckAnchor) {
					if (!player.startRiding(body, true, true)) {
						yield false;
					}
				}
				body.seats().apply(civ.state(), change);
				REQUESTS.drop(player.getUUID());
				civ.markDirty();
				sync(level, civ, body);
				yield true;
			}
			case ASKS -> {
				Optional<ServerPlayer> holder = body.seats().playerIn(targetSeat.get());
				if (holder.isEmpty()) {
					yield false;
				}
				long tick = level.getGameTime();
				if (!REQUESTS.ask(player.getUUID(), holder.get().getUUID(), body.getId(), targetSeat.get(), tick)) {
					player.sendOverlayMessage(Component.translatable("civilizations.seats.busy"));
					yield false;
				}
				if (ServerPlayNetworking.canSend(holder.get(), SeatAsk.TYPE)) {
					ServerPlayNetworking.send(holder.get(),
						new SeatAsk(player.getName().getString(), targetSeat.get(), SeatRequests.LASTS));
				}
				yield true;
			}
		};
	}

	public static boolean answer(ServerPlayer target, boolean yes) {
		ServerLevel level = target.level();
		long tick = level.getGameTime();
		Optional<Request> pending = REQUESTS.pending(target.getUUID(), tick);
		Optional<Request> accepted = REQUESTS.answer(target.getUUID(), yes, tick);
		if (pending.isEmpty()) {
			return false;
		}
		MinecraftServer server = level.getServer();
		ServerPlayer requester = findPlayer(level, pending.get().from());
		if (!yes) {
			if (requester != null) {
				requester.sendOverlayMessage(
					Component.translatable("civilizations.seats.refused", target.getName().getString()));
			}
			return true;
		}
		if (accepted.isEmpty() || requester == null) {
			return false;
		}
		Request request = accepted.get();
		Optional<CraftBody> targetBody = craftOf(target).filter(body -> body.getId() == request.craft());
		Optional<CraftBody> requesterBody = craftOf(requester).filter(body -> body.getId() == request.craft());
		if (targetBody.isEmpty() || requesterBody.isEmpty()) {
			return false;
		}
		CraftBody body = targetBody.get();
		CivServer civ = CivServer.get(server);
		SeatPlan plan = body.seats().plan(civ.state());
		SeatPlan swapped = plan.swap(requester.getUUID(), request.seat());
		if (swapped.equals(plan)) {
			return false;
		}
		if (requester.getVehicle() instanceof DeckAnchor && !requester.startRiding(body, true, true)) {
			return false;
		}
		body.seats().applyPlan(civ.state(), swapped);
		civ.markDirty();
		sync(level, civ, body);
		return true;
	}

	public static void sync(ServerLevel level, CivServer civ, CraftBody body) {
		SeatPlan plan = body.seats().plan(civ.state());
		if (plan.seats().size() <= 1) {
			return;
		}
		List<SeatRow> rows = rows(level, civ.state(), plan);
		for (Entity passenger : body.getPassengers()) {
			if (passenger instanceof ServerPlayer player) {
				int own = body.seats().seatOf(player).map(plan.seats()::indexOf).orElse(-1);
				sendIfChanged(player, new SeatList(body.getId(), rows, own));
			}
		}
	}

	public static void drop(UUID player) {
		REQUESTS.drop(player);
		LAST_SENT.remove(player);
	}

	static int sentCount(UUID player) {
		return SENT_COUNT.getOrDefault(player, 0);
	}

	static void reset() {
		REQUESTS.clear();
		LAST_SENT.clear();
		SENT_COUNT.clear();
	}

	private static void sendIfChanged(ServerPlayer player, SeatList list) {
		if (list.equals(LAST_SENT.get(player.getUUID()))) {
			return;
		}
		LAST_SENT.put(player.getUUID(), list);
		SENT_COUNT.merge(player.getUUID(), 1, Integer::sum);
		if (ServerPlayNetworking.canSend(player, SeatList.TYPE)) {
			ServerPlayNetworking.send(player, list);
		}
	}

	private static Optional<String> resolveSeat(SeatPlan plan, UUID player, int index) {
		if (index == SeatMove.NEXT) {
			return plan.next(player);
		}
		if (index < 0 || index >= plan.seats().size()) {
			return Optional.empty();
		}
		return Optional.of(plan.seats().get(index));
	}

	private static Optional<CraftBody> craftOf(ServerPlayer player) {
		if (player.getVehicle() instanceof CraftBody body) {
			return Optional.of(body);
		}
		if (player.getVehicle() instanceof DeckAnchor anchor) {
			return anchor.craft();
		}
		return Optional.empty();
	}

	private static List<SeatRow> rows(ServerLevel level, CivWorldState state, SeatPlan plan) {
		List<SeatRow> result = new ArrayList<>(plan.seats().size());
		for (String seat : plan.seats()) {
			switch (plan.occupant(seat)) {
				case Nobody ignored -> result.add(new SeatRow(seat, "", Kind.EMPTY));
				case Npc(SoldierId id) -> result.add(new SeatRow(seat, npcName(state, id), Kind.NPC));
				case Human(UUID id) -> {
					ServerPlayer player = findPlayer(level, id);
					String name = player != null ? player.getName().getString() : "";
					result.add(new SeatRow(seat, name, Kind.PLAYER));
				}
			}
		}
		return result;
	}

	private static ServerPlayer findPlayer(ServerLevel level, UUID id) {
		ServerPlayer listed = level.getServer().getPlayerList().getPlayer(id);
		if (listed != null) {
			return listed;
		}
		return level.getPlayerByUUID(id) instanceof ServerPlayer player ? player : null;
	}

	private static String npcName(CivWorldState state, SoldierId id) {
		for (Village village : state.villages) {
			if (village.id == id.villageId()) {
				for (Citizen citizen : village.citizens) {
					if (citizen.id == id.citizenId()) {
						return citizen.name;
					}
				}
			}
		}
		return "Soldier";
	}
}
