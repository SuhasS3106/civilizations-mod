package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.network.BuilderDebugPayload;
import io.github.suhass3106.civilizations.network.BuilderDebugPayload.Marker;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class BuilderDebug {
	private static final int PERIOD_TICKS = 5;
	private static final float TARGET_PARTICLE_SCALE = 1.5F;
	private static final int[] COLOURS = {
		0xE53935, 0x1E88E5, 0x43A047, 0xD81B60, 0x00ACC1, 0x8E24AA,
		0xFFFFFF, 0x212121, 0xF48FB1, 0x6D4C41, 0x1A237E, 0x00796B
	};
	private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();

	private BuilderDebug() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(BuilderDebug::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
			WATCHERS.remove(handler.getPlayer().getUUID()));
	}

	public static boolean toggle(ServerPlayer player) {
		if (WATCHERS.add(player.getUUID())) {
			return true;
		}
		WATCHERS.remove(player.getUUID());
		ServerPlayNetworking.send(player, BuilderDebugPayload.off());
		return false;
	}

	private static void tick(MinecraftServer server) {
		if (WATCHERS.isEmpty() || server.getTickCount() % PERIOD_TICKS != 0) {
			return;
		}
		CivServer civ = CivServer.get(server);
		for (UUID id : WATCHERS) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null) {
				WATCHERS.remove(id);
				continue;
			}
			Villages.nearest(civ.state(), Positions.toPos(player.blockPosition()))
				.map(village -> snapshot(civ, village))
				.ifPresent(payload -> {
					ServerPlayNetworking.send(player, payload);
					outlineTargets(player, payload);
				});
		}
	}

	private static void outlineTargets(ServerPlayer player, BuilderDebugPayload payload) {
		ServerLevel level = player.level();
		for (Marker marker : payload.builders()) {
			marker.target().ifPresent(pos -> outline(level, player, pos, new DustParticleOptions(marker.colour(),
				TARGET_PARTICLE_SCALE)));
		}
	}

	private static void outline(ServerLevel level, ServerPlayer player, BlockPos pos, DustParticleOptions dust) {
		for (int corner = 0; corner < 8; corner++) {
			double x = pos.getX() + (corner & 1);
			double y = pos.getY() + ((corner >> 1) & 1);
			double z = pos.getZ() + ((corner >> 2) & 1);
			level.sendParticles(player, dust, true, true, x, y, z, 1, 0, 0, 0, 0);
		}
		level.sendParticles(player, dust, true, true, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
			1, 0, 0, 0, 0);
	}

	private static BuilderDebugPayload snapshot(CivServer civ, Village village) {
		List<Citizen> builders = village.citizens.stream()
			.filter(c -> c.job == Job.BUILDER)
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();
		List<Marker> markers = new ArrayList<>();
		List<BlockPos> scaffolding = new ArrayList<>();
		for (int i = 0; i < builders.size(); i++) {
			int colour = COLOURS[i % COLOURS.length];
			civ.bodies().body(village.id, builders.get(i).id)
				.filter(CitizenEntity::isAlive)
				.ifPresent(body -> {
					markers.add(new Marker(body.getId(), colour, target(body)));
					scaffolding.addAll(body.intendedScaffolding());
				});
		}
		return new BuilderDebugPayload(true, markers, scaffolding);
	}

	private static Optional<BlockPos> target(CitizenEntity body) {
		return body.task()
			.map(item -> Positions.toBlockPos(item.pos()))
			.or(() -> Optional.ofNullable(body.getNavigation().getTargetPos()));
	}
}
