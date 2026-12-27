package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.DockGround;
import io.github.suhass3106.civilizations.construction.DockPaths;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.TownWalls;
import io.github.suhass3106.civilizations.military.craft.LevelGround;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch;
import io.github.suhass3106.civilizations.sim.growth.SiteSearch.Site;
import io.github.suhass3106.civilizations.sim.military.craft.DockFront;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailReservations;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class DockSearch {
	static final int MAX_FITS = 3000;
	static final int MAX_PATHS = 3;
	private static final int NEXT_COAST = 4 * DockPaths.SAME_COAST;
	private static final Logger LOGGER = LoggerFactory.getLogger(DockSearch.class);
	private static final int GRID = 8;
	private static final int BACK_TO_THE_COAST = 24;
	private static final int FORWARD_SHIFTS = 6;
	private static final double NANOS_IN_A_MILLI = 1_000_000;

	record Place(Site site, PathPlan path) {
	}

	record Result(Optional<Place> place, boolean surveying, boolean missesChunks) {
	}

	private record Aim(Pos origin, int rotation) {
	}

	private final ServerLevel level;
	private final CivServer civ;
	private final Village village;
	private final BuildingDefinition definition;
	private final Set<Pos> network;
	private final LevelDefinition levelOne;
	private final List<Template> rotations;
	private final LevelGround water;
	private final SiteSearch.Ground coast;
	private final Set<Pos> walls;
	private final Set<Aim> tried = new HashSet<>();
	private final List<Pos> withoutAPath = new ArrayList<>();
	private int fits;
	private int paths;
	private boolean surveying;
	private boolean missesChunks;

	private DockSearch(ServerLevel level, CivServer civ, Village village, BuildingDefinition definition, Set<Pos> network) {
		this.level = level;
		this.civ = civ;
		this.village = village;
		this.definition = definition;
		this.network = network;
		levelOne = definition.levels().getFirst();
		rotations = GrowthService.rotations(civ, levelOne);
		water = new LevelGround(level, level.getMinY());
		coast = DockGround.of(level, definition);
		walls = TownWalls.columns(level, village);
	}

	static Result find(ServerLevel level, CivServer civ, Village village, BuildingDefinition definition, Set<Pos> network) {
		long start = System.nanoTime();
		DockSearch search = new DockSearch(level, civ, village, definition, network);
		Optional<Place> place = search.nearestPlace();
		LOGGER.info("Dock search of village {}: {} places and {} paths in {} ms", village.id, search.fits, search.paths,
			String.format("%.1f", (System.nanoTime() - start) / NANOS_IN_A_MILLI));
		return new Result(place, search.surveying, search.missesChunks);
	}

	private Optional<Place> nearestPlace() {
		for (Pos point : waterPoints()) {
			for (int rotation = 0; rotation < rotations.size(); rotation++) {
				Optional<Place> place = atTheCoast(point, rotation);
				if (place.isPresent() || surveying || fits >= MAX_FITS || paths >= MAX_PATHS) {
					return place;
				}
			}
		}
		return Optional.empty();
	}

	private List<Pos> waterPoints() {
		int reach = definition.reach(village);
		int depth = definition.waterside().orElseThrow().depth();
		List<Pos> points = new ArrayList<>();
		for (int dx = -reach; dx <= reach; dx += GRID) {
			for (int dz = -reach; dz <= reach; dz += GRID) {
				Pos point = village.centre.offset(dx, 0, dz);
				if (dx * dx + dz * dz > reach * reach) {
					continue;
				}
				if (!isLoaded(point.x(), point.z())) {
					missesChunks = true;
				} else if (water.waterDepth(point.x(), point.z()) >= depth) {
					points.add(point);
				}
			}
		}
		points.sort(Comparator.comparingDouble(point -> point.horizontalDistance(village.centre)));
		return points;
	}

	private Optional<Place> atTheCoast(Pos point, int rotation) {
		Template template = rotations.get(rotation);
		DockFront front = DockFront.of(template.at(new Pos(0, 0, 0)).footprint(), rotation);
		int outX = (int) front.outward().x();
		int outZ = (int) front.outward().z();
		int back = 1;
		while (back <= BACK_TO_THE_COAST && isWater(point.x() - outX * back, point.z() - outZ * back)) {
			back++;
		}
		if (back > BACK_TO_THE_COAST) {
			return Optional.empty();
		}
		Vec3d middle = front.middle();
		for (int forward = 0; forward <= FORWARD_SHIFTS && fits < MAX_FITS && paths < MAX_PATHS && !surveying; forward++) {
			Pos origin = new Pos((int) Math.floor(point.x() - outX * (back - forward) - middle.x()), village.centre.y(),
				(int) Math.floor(point.z() - outZ * (back - forward) - middle.z()));
			Optional<Place> place = at(new Aim(origin, rotation), template);
			if (place.isPresent()) {
				return place;
			}
		}
		return Optional.empty();
	}

	private Optional<Place> at(Aim aim, Template template) {
		if (!tried.add(aim)) {
			return Optional.empty();
		}
		fits++;
		Site aimed = new Site(aim.origin(), aim.rotation(), template.at(aim.origin()));
		if (!PlacementService.loaded(level, aimed.placed().footprint(), (int) DockFront.BERTH_SPACE * 3)) {
			return Optional.empty();
		}
		Optional<Site> fitted = coast.fit(aimed, template).filter(this::isFree);
		if (fitted.isEmpty()) {
			return Optional.empty();
		}
		DockPaths.Answer answer = DockPaths.plan(level, civ, village, fitted.get().placed(), network);
		paths++;
		withoutAPath.add(fitted.get().placed().entrance());
		surveying |= answer.surveying();
		missesChunks |= answer.missesChunks();
		return answer.problem().isEmpty() ? Optional.of(new Place(fitted.get(), answer.path())) : Optional.empty();
	}

	private boolean isFree(Site site) {
		Set<Pos> footprint = site.placed().footprint();
		return withoutAPath.stream().noneMatch(old -> old.horizontalDistance(site.placed().entrance()) <= NEXT_COAST)
			&& DockPaths.canStart(level, civ, village, site.placed())
			&& PlacementValidator.validate(village, village, levelOne, footprint, site.placed().entrance(), network,
				definition.buffer(), false, definition.reach(village)).stream().allMatch(Invalid.NOT_ON_ROAD::equals)
			&& footprint.stream().noneMatch(pos -> walls.contains(new Pos(pos.x(), 0, pos.z())))
			&& !PlacementValidator.overlapsOtherVillage(village, civ.state().villages, footprint, definition.buffer())
			&& !RailReservations.blocked(civ.state().rail, footprint, village.id, RailEdge.NONE);
	}

	private boolean isWater(int x, int z) {
		return isLoaded(x, z) && water.waterDepth(x, z) > 0;
	}

	private boolean isLoaded(int x, int z) {
		return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
	}
}
