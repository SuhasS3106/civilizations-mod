package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BlockNames;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.placement.EntranceSide;
import io.github.suhass3106.civilizations.sim.placement.PathGround;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PathPlanner;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class DockPaths {
	public static final int SAME_COAST = 8;
	private static final int LARGEST_TICKET = 10;

	public record Answer(PathPlan path, Optional<Invalid> problem, boolean surveying, boolean missesChunks) {
		static Answer refused(Invalid problem, boolean surveying, boolean missesChunks) {
			return new Answer(PathPlan.NONE, Optional.of(problem), surveying, missesChunks);
		}
	}

	private DockPaths() {
	}

	public static Answer plan(ServerLevel level, CivServer civ, Village village, PlacedTemplate site, Set<Pos> network) {
		DockPathSearch search = new DockPathSearch(level, civ, village, site, network,
			civ.roads().pathGround(level, civ, village));
		search.search(Long.MAX_VALUE);
		return search.answer().orElseThrow();
	}

	public static boolean canStart(PathGround ground, PlacedTemplate site) {
		Set<Pos> columns = site.footprint().stream().map(p -> new Pos(p.x(), 0, p.z())).collect(Collectors.toSet());
		Pos entrance = site.entrance();
		return EntranceSide.outward(columns, entrance)
			.map(side -> ground.at(entrance.x() + 2 * side.x(), entrance.z() + 2 * side.z()))
			.filter(column -> column.kind() != PathGround.Kind.BLOCKED
				&& Math.abs(column.y() - entrance.y() + 1) <= PathPlanner.MAX_CHANGE)
			.isPresent();
	}

	public static Set<Pos> withPlannedPaths(Village village, Set<Pos> network) {
		if (village.paths.isEmpty() || village.constructionQueue.isEmpty() && village.backlog.isEmpty()) {
			return network;
		}
		Set<Pos> roads = new HashSet<>(network);
		roads.addAll(village.paths);
		return roads;
	}

	public static boolean loadTheTown(ServerLevel level, Village village) {
		int radius = village.buildRadius + WorldRoads.SCAN_MARGIN;
		Pos centre = village.centre;
		if (LoadedLand.isLoaded(level, centre.x() - radius, centre.z() - radius, centre.x() + radius,
				centre.z() + radius)) {
			return false;
		}
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL,
			ChunkPos.containing(new BlockPos(centre.x(), centre.y(), centre.z())),
			Math.min(LARGEST_TICKET, (radius >> 4) + 1));
		return true;
	}

	static String surface(ServerLevel level, CivServer civ, PathPlan path, Set<Pos> roads) {
		Pos end = path.line().getLast();
		WorldTerrain terrain = new WorldTerrain(level);
		return end.neighbours4().stream()
			.flatMap(side -> java.util.stream.Stream.of(side, side.offset(0, 1, 0), side.offset(0, -1, 0)))
			.filter(roads::contains)
			.map(road -> BlockNames.id(terrain.blockAt(road)))
			.filter(civ.roads()::isPathBlock)
			.findFirst().orElse(PathPlan.DEFAULT_SURFACE);
	}
}
