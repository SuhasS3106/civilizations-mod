package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.construction.LandRights.Land;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.placement.EntranceSide;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PathPlanner;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

public final class DockPaths {
	private static final int LARGEST_TICKET = 10;

	public record Answer(PathPlan path, Optional<Invalid> problem, boolean surveying, boolean missesChunks) {
		private static Answer refused(Invalid problem, boolean surveying, boolean missesChunks) {
			return new Answer(PathPlan.NONE, Optional.of(problem), surveying, missesChunks);
		}
	}

	private DockPaths() {
	}

	public static Answer plan(ServerLevel level, CivServer civ, Village village, PlacedTemplate site, Set<Pos> network) {
		LandRights land = new LandRights(level, civ, village);
		if (land.anyOf(site.footprint(), Land.FOREIGN)) {
			return Answer.refused(Invalid.FOREIGN_LAND, false, false);
		}
		boolean surveying = land.anyOf(site.footprint(), Land.UNKNOWN);
		Set<Pos> roads = withPlannedPaths(village, network);
		if (RoadNetwork.touches(site.entrance(), roads)) {
			return surveying ? Answer.refused(Invalid.NO_PATH, true, false)
				: new Answer(PathPlan.NONE, Optional.empty(), false, false);
		}
		Set<Pos> columns = site.footprint().stream().map(p -> new Pos(p.x(), 0, p.z())).collect(Collectors.toSet());
		WorldPathGround ground = new WorldPathGround(level, civ, village, land, columns);
		Optional<PathPlan> path = EntranceSide.outward(columns, site.entrance())
			.flatMap(outward -> PathPlanner.plan(site.entrance(), outward, roads, ground));
		boolean missing = ground.missesChunks() || network.isEmpty();
		if (path.isEmpty()) {
			return Answer.refused(Invalid.NO_PATH, surveying, missing);
		}
		if (surveying || land.anyOf(path.get().blocks(), Land.UNKNOWN)) {
			return Answer.refused(Invalid.NO_PATH, true, missing);
		}
		return new Answer(path.get().withSurface(surface(level, civ, path.get(), roads)), Optional.empty(), false, missing);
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
		if (PlacementService.chunksLoaded(level, centre.x() - radius, centre.z() - radius, centre.x() + radius,
				centre.z() + radius)) {
			return false;
		}
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL,
			ChunkPos.containing(new BlockPos(centre.x(), centre.y(), centre.z())),
			Math.min(LARGEST_TICKET, (radius >> 4) + 1));
		return true;
	}

	private static String surface(ServerLevel level, CivServer civ, PathPlan path, Set<Pos> roads) {
		Pos end = path.line().getLast();
		WorldTerrain terrain = new WorldTerrain(level);
		return end.neighbours4().stream()
			.flatMap(side -> java.util.stream.Stream.of(side, side.offset(0, 1, 0), side.offset(0, -1, 0)))
			.filter(roads::contains)
			.map(road -> BlockStrings.id(terrain.blockAt(road)))
			.filter(civ.roads()::isPathBlock)
			.findFirst().orElse(PathPlan.DEFAULT_SURFACE);
	}
}
