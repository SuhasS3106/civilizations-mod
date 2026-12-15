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
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class BuilderDebug {
	private static final int PERIOD_TICKS = 5;
	private static final int[] COLOURS = {
		0xE53935, 0x1E88E5, 0x43A047, 0xD81B60, 0x00ACC1, 0x8E24AA,
		0xFFFFFF, 0x212121, 0xF48FB1, 0x6D4C41, 0x1A237E, 0x00796B
	};
	private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();

	private BuilderDebug() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(BuilderDebug::tick);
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
				.ifPresent(village -> ServerPlayNetworking.send(player, snapshot(civ, village)));
		}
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
