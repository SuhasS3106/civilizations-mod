package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public final class DebugOverlay {
	private static final int PERIOD_TICKS = 10;
	private static final int RING_SPACING = 2;
	private static final int MIN_RING_POINTS = 8;
	private static final int CENTRE_PARTICLES = 12;
	private static final double CENTRE_SPREAD = 0.4;

	private static int remaining;

	private DebugOverlay() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(DebugOverlay::tick);
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % PERIOD_TICKS == 0) {
			render(server);
		}
	}

	public static void render(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		for (UUID id : civ.overlayPlayers()) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null && player.level().dimension() == Level.OVERWORLD) {
				renderFor(civ, player);
			}
		}
	}

	static int renderFor(CivServer civ, ServerPlayer player) {
		remaining = civ.overlayMaxParticlesPerTick();
		Villages.containing(civ.state(), Positions.toPos(player.blockPosition())).ifPresentOrElse(
			village -> show(civ, player, village),
			() -> player.sendOverlayMessage(Component.translatable("civilizations.overlay.no_settlement")));
		return civ.overlayMaxParticlesPerTick() - remaining;
	}

	private static void show(CivServer civ, ServerPlayer player, Village village) {
		Village shown = civ.knownVillages().known(village, Optional.of(LevelGround.vector(player.position())));
		ServerLevel level = player.level();
		drawRing(level, player, shown);
		drawCentre(level, player, shown.centre);
		shown.buildings.forEach(building -> drawFootprint(level, player, building.footprint()));
		shown.constructionQueue.forEach(job -> drawJobArea(level, player, civ, job));
		player.sendOverlayMessage(statusLine(shown));
	}

	private static void drawRing(ServerLevel level, ServerPlayer player, Village village) {
		if (village.buildRadius <= 0) {
			return;
		}
		int points = Math.max(MIN_RING_POINTS, (int) Math.ceil(2 * Math.PI * village.buildRadius / RING_SPACING));
		for (int i = 0; i < points; i++) {
			double angle = 2 * Math.PI * i / points;
			int x = village.centre.x() + (int) Math.round(village.buildRadius * Math.cos(angle));
			int z = village.centre.z() + (int) Math.round(village.buildRadius * Math.sin(angle));
			drawAtSurface(level, player, ParticleTypes.END_ROD, x, z);
		}
	}

	private static void drawAtSurface(ServerLevel level, ServerPlayer player, ParticleOptions particle, int x, int z) {
		if (level.hasChunkAt(new BlockPos(x, level.getMinY(), z))) {
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			emit(level, player, particle, x + 0.5, y + 0.5, z + 0.5, 1, 0);
		}
	}

	private static void drawCentre(ServerLevel level, ServerPlayer player, Pos centre) {
		emit(level, player, ParticleTypes.HAPPY_VILLAGER,
			centre.x() + 0.5, centre.y() + 1.5, centre.z() + 0.5, CENTRE_PARTICLES, CENTRE_SPREAD);
	}

	private static void drawFootprint(ServerLevel level, ServerPlayer player, Set<Pos> footprint) {
		for (Pos pos : footprint) {
			if (pos.neighbours4().stream().anyMatch(neighbour -> !footprint.contains(neighbour))) {
				emit(level, player, ParticleTypes.FLAME, pos.x() + 0.5, pos.y() + 1.1, pos.z() + 0.5, 1, 0);
			}
		}
	}

	private static void drawJobArea(ServerLevel level, ServerPlayer player, CivServer civ, ConstructionJob job) {
		Set<Pos> footprint = job.target.footprint();
		if (footprint.isEmpty()) {
			return;
		}
		int buffer = civ.definitions().get(job.target.definitionId()).map(d -> d.buffer()).orElse(0);
		int minX = footprint.stream().mapToInt(Pos::x).min().getAsInt() - buffer;
		int maxX = footprint.stream().mapToInt(Pos::x).max().getAsInt() + buffer;
		int minZ = footprint.stream().mapToInt(Pos::z).min().getAsInt() - buffer;
		int maxZ = footprint.stream().mapToInt(Pos::z).max().getAsInt() + buffer;
		int y = footprint.stream().mapToInt(Pos::y).min().getAsInt();
		for (int x = minX; x <= maxX; x++) {
			drawJobPoint(level, player, x, y, minZ);
			drawJobPoint(level, player, x, y, maxZ);
		}
		for (int z = minZ + 1; z < maxZ; z++) {
			drawJobPoint(level, player, minX, y, z);
			drawJobPoint(level, player, maxX, y, z);
		}
	}

	private static void drawJobPoint(ServerLevel level, ServerPlayer player, int x, int y, int z) {
		emit(level, player, ParticleTypes.SOUL_FIRE_FLAME, x + 0.5, y + 1.1, z + 0.5, 1, 0);
	}

	private static void emit(ServerLevel level, ServerPlayer player, ParticleOptions particle,
			double x, double y, double z, int count, double spread) {
		if (remaining < count) {
			remaining = 0;
			return;
		}
		remaining -= count;
		level.sendParticles(player, particle, true, true, x, y, z, count, spread, spread, spread, 0);
	}

	private static Component statusLine(Village village) {
		return Component.translatable("civilizations.overlay.status",
			village.name,
			String.format(Locale.ROOT, "%.0f", village.approval.value()),
			village.treasury.balance(),
			village.food,
			village.citizens.size(),
			jobText(village));
	}

	private static Component jobText(Village village) {
		if (village.constructionQueue.isEmpty()) {
			return Component.translatable("civilizations.overlay.no_job");
		}
		ConstructionJob job = village.constructionQueue.get(0);
		return Component.translatable("civilizations.overlay.job", job.id, job.nextIndex(), job.items().size());
	}
}
