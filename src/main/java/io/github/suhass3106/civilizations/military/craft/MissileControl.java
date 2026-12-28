package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.network.PayloadGuard;
import io.github.suhass3106.civilizations.network.RemotePayloads.MissileState;
import io.github.suhass3106.civilizations.network.RemotePayloads.MissileSteer;
import io.github.suhass3106.civilizations.sim.military.battle.SteeredFlight;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class MissileControl {
	public static final double MAX_RANGE = 1000.0;
	public static final int STATE_SYNC_INTERVAL = 5;
	private static final int PACKET_RATE = 40;

	private static final PayloadGuard GUARD = new PayloadGuard(PACKET_RATE);
	private static final Map<UUID, MissileProjectile> BY_PLAYER = new HashMap<>();
	private static final Map<Integer, UUID> BY_MISSILE = new HashMap<>();

	private MissileControl() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(MissileSteer.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (GUARD.allowRate(player.getUUID(), System.currentTimeMillis())) {
				steer(player, payload.yaw(), payload.pitch(), payload.lever());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> unlink(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BY_PLAYER.clear();
			BY_MISSILE.clear();
		});
	}

	public static boolean isSteerableLauncher(CraftBody body, WeaponType weapon) {
		return body != null && weapon != null && weapon.guided() && !body.kind().hasAPilot();
	}

	public static boolean isSteering(ServerPlayer player) {
		return missileOf(player).isPresent();
	}

	public static Optional<MissileProjectile> missileOf(ServerPlayer player) {
		if (player == null) {
			return Optional.empty();
		}
		MissileProjectile missile = BY_PLAYER.get(player.getUUID());
		if (missile == null || missile.isRemoved()
				|| RemoteView.eye(player).filter(eye -> eye == missile).isEmpty()) {
			unlink(player.getUUID());
			return Optional.empty();
		}
		return Optional.of(missile);
	}

	public static boolean start(ServerPlayer player, MissileProjectile missile) {
		if (player == null || missile == null || missile.isRemoved()) {
			return false;
		}
		if (isSteering(player) || RemoteView.isOn(player)) {
			return false;
		}
		if (!RemoteView.start(player, missile)) {
			return false;
		}
		BY_PLAYER.put(player.getUUID(), missile);
		BY_MISSILE.put(missile.getId(), player.getUUID());
		SteeredFlight flight = missile.steeredFlight();
		if (flight != null) {
			sendState(player, missile, flight);
		}
		return true;
	}

	public static boolean steer(ServerPlayer player, float yaw, float pitch, byte lever) {
		Optional<MissileProjectile> found = missileOf(player);
		if (found.isEmpty() || !PayloadGuard.isFinite(yaw) || !PayloadGuard.isFinite(pitch)) {
			return false;
		}
		found.get().steer(yaw, pitch, lever);
		return true;
	}

	static boolean onMissileTick(ServerLevel level, MissileProjectile missile, SteeredFlight flight, Vec3 launchOrigin) {
		UUID opId = BY_MISSILE.get(missile.getId());
		if (missile.position().distanceTo(launchOrigin) > MAX_RANGE) {
			if (opId != null) {
				unlink(opId);
				ServerPlayer op = level.getServer().getPlayerList().getPlayer(opId);
				if (op != null) {
					RemoteView.end(op, RemoteView.End.SIGNAL);
				}
			}
			return false;
		}
		if (opId != null) {
			ServerPlayer op = level.getServer().getPlayerList().getPlayer(opId);
			if (op == null || RemoteView.eye(op).filter(eye -> eye == missile).isEmpty()) {
				unlink(opId);
			} else if (level.getGameTime() % STATE_SYNC_INTERVAL == 0) {
				sendState(op, missile, flight);
			}
		}
		return true;
	}

	static void onMissileEnd(ServerLevel level, MissileProjectile missile) {
		UUID opId = BY_MISSILE.remove(missile.getId());
		if (opId != null) {
			BY_PLAYER.remove(opId);
			ServerPlayer op = level.getServer().getPlayerList().getPlayer(opId);
			if (op != null && RemoteView.eye(op).filter(eye -> eye == missile).isPresent()) {
				RemoteView.end(op, RemoteView.End.DESTROYED);
			}
		}
	}

	private static void unlink(UUID playerId) {
		MissileProjectile removed = BY_PLAYER.remove(playerId);
		if (removed != null) {
			BY_MISSILE.remove(removed.getId());
		}
	}

	private static void sendState(ServerPlayer player, MissileProjectile missile, SteeredFlight flight) {
		if (ServerPlayNetworking.canSend(player, MissileState.TYPE)) {
			ServerPlayNetworking.send(player,
				new MissileState(missile.getId(), (float) flight.fuelShare(), (float) flight.pace()));
		}
	}
}
