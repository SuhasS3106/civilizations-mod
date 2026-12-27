package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.construction.DockGround;
import io.github.suhass3106.civilizations.construction.DockPathSearch;
import io.github.suhass3106.civilizations.construction.DockPaths;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.TownWalls;
import io.github.suhass3106.civilizations.construction.WorldPathGround;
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

	private record Aim(Pos origin, int rotation) {
	}

	private record PathTo(Site site, DockPathSearch search) {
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
	private final WorldPathGround pathGround;
	private final int reach;
	private final int pointsInARow;
	private final List<Pos> waterPoints = new ArrayList<>();
	private final List<Aim> aims = new ArrayList<>();
	private final Set<Aim> tried = new HashSet<>();
	private final List<Pos> withoutAPath = new ArrayList<>();
	private int nextPoint;
	private int nextCoast;
	private Optional<Site> atTheWater = Optional.empty();
	private Optional<Site> free = Optional.empty();
	private Optional<PathTo> path = Optional.empty();
	private Optional<Place> place = Optional.empty();
	private boolean finished;
	private int fits;
	private int paths;
	private boolean surveying;
	private boolean missesChunks;
	private int parts;
	private long nanos;
	private long slowestPart;

	DockSearch(ServerLevel level, CivServer civ, Village village, BuildingDefinition definition, Set<Pos> network) {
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
		pathGround = civ.roads().pathGround(level, civ, village);
		reach = definition.reach(village);
		pointsInARow = 2 * (reach / GRID) + 1;
	}

	Village village() {
		return village;
	}

	BuildingDefinition definition() {
		return definition;
	}

	Set<Pos> network() {
		return network;
	}

	boolean isFinished() {
		return finished;
	}

	Optional<Place> place() {
		return place;
	}

	boolean surveying() {
		return surveying;
	}

	boolean missesChunks() {
		return missesChunks;
	}

	long search(long limit) {
		long start = System.nanoTime();
		long work = 0;
		while (!finished && work < limit) {
			work += step(limit - work);
		}
		long part = System.nanoTime() - start;
		parts++;
		nanos += part;
		slowestPart = Math.max(slowestPart, part);
		if (finished) {
			LOGGER.info("Dock search of village {}: {} places and {} paths in {} ms, {} parts, slowest part {} ms",
				village.id, fits, paths, millis(nanos), parts, millis(slowestPart));
		}
		return work;
	}

	private static String millis(long nanos) {
		return String.format("%.1f", nanos / NANOS_IN_A_MILLI);
	}

	private long step(long limit) {
		if (path.isPresent()) {
			return searchPath(path.get(), limit);
		}
		if (free.isPresent()) {
			return startPath(free.get());
		}
		if (atTheWater.isPresent()) {
			return checkPlace(atTheWater.get());
		}
		if (nextPoint < pointsInARow * pointsInARow) {
			return readPoint();
		}
		if (surveying || fits >= MAX_FITS || paths >= MAX_PATHS) {
			finished = true;
			return 1;
		}
		if (!aims.isEmpty()) {
			return tryPlace(aims.removeFirst());
		}
		if (nextCoast < waterPoints.size() * rotations.size()) {
			return aimAtTheCoast();
		}
		finished = true;
		return 1;
	}

	private long readPoint() {
		int dx = GRID * (nextPoint / pointsInARow - pointsInARow / 2);
		int dz = GRID * (nextPoint % pointsInARow - pointsInARow / 2);
		nextPoint++;
		Pos point = village.centre.offset(dx, 0, dz);
		if (dx * dx + dz * dz <= reach * reach) {
			if (!isLoaded(point.x(), point.z())) {
				missesChunks = true;
			} else if (water.waterDepth(point.x(), point.z()) >= definition.waterside().orElseThrow().depth()) {
				waterPoints.add(point);
			}
		}
		if (nextPoint == pointsInARow * pointsInARow) {
			waterPoints.sort(Comparator.comparingDouble(each -> each.horizontalDistance(village.centre)));
		}
		return 1;
	}

	private long aimAtTheCoast() {
		Pos point = waterPoints.get(nextCoast / rotations.size());
		int rotation = nextCoast % rotations.size();
		nextCoast++;
		Set<Pos> footprint = rotations.get(rotation).at(new Pos(0, 0, 0)).footprint();
		DockFront front = DockFront.of(footprint, rotation);
		int outX = (int) front.outward().x();
		int outZ = (int) front.outward().z();
		int back = 1;
		while (back <= BACK_TO_THE_COAST && isWater(point.x() - outX * back, point.z() - outZ * back)) {
			back++;
		}
		Vec3d middle = front.middle();
		for (int forward = 0; back <= BACK_TO_THE_COAST && forward <= FORWARD_SHIFTS; forward++) {
			aims.add(new Aim(new Pos((int) Math.floor(point.x() - outX * (back - forward) - middle.x()),
				village.centre.y(), (int) Math.floor(point.z() - outZ * (back - forward) - middle.z())), rotation));
		}
		return back + footprint.size();
	}

	private long tryPlace(Aim aim) {
		if (!tried.add(aim)) {
			return 1;
		}
		fits++;
		Template template = rotations.get(aim.rotation());
		long work = template.footprint().size();
		Site aimed = new Site(aim.origin(), aim.rotation(), template.at(aim.origin()));
		if (!PlacementService.loaded(level, aimed.placed().footprint(), (int) DockFront.BERTH_SPACE * 3)) {
			return work;
		}
		atTheWater = coast.fit(aimed, template);
		return work;
	}

	private long checkPlace(Site site) {
		atTheWater = Optional.empty();
		free = Optional.of(site).filter(this::isFree);
		return DockSearches.WORK_IN_A_TICK;
	}

	private long startPath(Site site) {
		free = Optional.empty();
		path = Optional.of(new PathTo(site,
			new DockPathSearch(level, civ, village, site.placed(), network, pathGround)));
		return DockSearches.WORK_IN_A_TICK;
	}

	private long searchPath(PathTo target, long limit) {
		long work = target.search().search(limit);
		target.search().answer().ifPresent(answer -> {
			path = Optional.empty();
			paths++;
			withoutAPath.add(target.site().placed().entrance());
			surveying |= answer.surveying();
			missesChunks |= answer.missesChunks();
			if (answer.problem().isEmpty()) {
				place = Optional.of(new Place(target.site(), answer.path()));
				finished = true;
			}
		});
		return work + 1;
	}

	private boolean isFree(Site site) {
		Set<Pos> footprint = site.placed().footprint();
		return withoutAPath.stream().noneMatch(old -> old.horizontalDistance(site.placed().entrance()) <= NEXT_COAST)
			&& DockPaths.canStart(pathGround, site.placed())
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
