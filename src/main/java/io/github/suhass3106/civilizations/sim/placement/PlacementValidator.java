package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailReservations;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class PlacementValidator {
	public enum Invalid {
		OUTSIDE_RADIUS,
		NOT_YOUR_VILLAGE,
		OVERLAPS_JOB,
		REQUIREMENTS,
		NOT_ON_ROAD,
		OVERLAPS_BUILDING,
		CANNOT_AFFORD,
		OVERLAPS_CENTRE,
		NOT_UPGRADABLE,
		BUSY,
		OTHER_VILLAGE,
		RAIL_RESERVED,
		STATION_BUSY,
		TRACKS_BLOCKED,
		NO_DEEP_WATER,
		NEEDS_OUTPOST,
		TOO_FAR,
		NO_PATH,
		FOREIGN_LAND,
		TOO_STEEP
	}

	public record Blocker(Building building, boolean site) {
	}

	private PlacementValidator() {
	}

	public static List<Blocker> throatBlockers(Village own, Collection<Village> allVillages, Set<Pos> throatColumns) {
		Set<Pos> columns = Pos.columns(throatColumns);
		List<Blocker> blockers = new ArrayList<>();
		Stream.concat(Stream.of(own), allVillages.stream().filter(v -> v.id != own.id)).forEach(v -> {
			v.buildings.stream()
				.filter(b -> overlaps(columns, b.footprint()))
				.forEach(b -> blockers.add(new Blocker(b, false)));
			v.constructionQueue.stream()
				.filter(j -> overlaps(columns, j.target.footprint()))
				.forEach(j -> blockers.add(new Blocker(j.target, true)));
		});
		return blockers;
	}

	public static List<Invalid> explainForeignSite(List<Invalid> problems, Village own, Collection<Village> foreign,
			Pos site) {
		if (insideRadius(own, site) || foreign.stream().noneMatch(v -> insideRadius(v, site))) {
			return problems;
		}
		return problems.stream().map(p -> p == Invalid.OUTSIDE_RADIUS ? Invalid.NOT_YOUR_VILLAGE : p).toList();
	}

	private static boolean insideRadius(Village village, Pos pos) {
		return pos.horizontalDistance(village.centre) <= village.buildRadius;
	}

	public static boolean requirementsMet(Village village, LevelDefinition level) {
		return level.requires().stream().allMatch(r -> r.isMet(village));
	}

	public static Village whoNeedsTheBuildings(Village village, Village funds, LevelDefinition level) {
		return level.effects().stops().isEmpty() ? village : funds;
	}

	public static boolean overlapsOtherVillage(Village own, Collection<Village> all, Set<Pos> footprint, int buffer) {
		Set<Pos> columns = Pos.columns(footprint);
		return all.stream().filter(v -> v.id != own.id).anyMatch(v ->
			v.buildings.stream().anyMatch(b -> overlaps(columns, b.footprint()))
				|| v.constructionQueue.stream().anyMatch(j -> overlaps(columns, j.target.footprint()))
				|| containsCentre(columns, buffer, v.centre));
	}

	public static List<Invalid> validate(Village village, LevelDefinition level, Set<Pos> footprint, Pos entrance,
			Set<Pos> network, int buffer, boolean demolishConfirmed) {
		return validate(village, village, level, footprint, entrance, network, buffer, demolishConfirmed);
	}

	public static List<Invalid> validate(Village village, Village funds, LevelDefinition level, Set<Pos> footprint,
			Pos entrance, Set<Pos> network, int buffer, boolean demolishConfirmed) {
		return validate(village, funds, level, footprint, entrance, network, buffer, demolishConfirmed,
			village.buildRadius);
	}

	public static List<Invalid> validate(Village village, Village funds, LevelDefinition level, Set<Pos> footprint,
			Pos entrance, Set<Pos> network, int buffer, boolean demolishConfirmed, int reach) {
		List<Invalid> problems = new ArrayList<>();
		Set<Pos> columns = Pos.columns(footprint);

		if (footprint.stream().anyMatch(p -> p.horizontalDistance(village.centre) > reach)) {
			problems.add(Invalid.OUTSIDE_RADIUS);
		}
		if (village.constructionQueue.stream().anyMatch(j -> overlaps(columns, j.target.footprint()))) {
			problems.add(Invalid.OVERLAPS_JOB);
		}
		if (!requirementsMet(whoNeedsTheBuildings(village, funds, level), level)) {
			problems.add(Invalid.REQUIREMENTS);
		}
		if (!startsOutpost(village) && !RoadNetwork.touches(entrance, network)) {
			problems.add(Invalid.NOT_ON_ROAD);
		}
		if (!demolishConfirmed && village.buildings.stream().anyMatch(b -> overlaps(columns, b.footprint()))) {
			problems.add(Invalid.OVERLAPS_BUILDING);
		}
		if (containsCentre(columns, buffer, village.centre)) {
			problems.add(Invalid.OVERLAPS_CENTRE);
		}
		if (!Cost.canPayAll(level.cost(), funds)) {
			problems.add(Invalid.CANNOT_AFFORD);
		}
		return problems;
	}

	public static boolean isTooSteep(Set<Pos> footprint, TerrainView terrain, int maxDifference) {
		IntSummaryStatistics heights = Pos.columns(footprint).stream()
			.mapToInt(column -> terrain.surfaceY(column.x(), column.z())).summaryStatistics();
		return heights.getCount() > 0 && heights.getMax() - heights.getMin() > maxDifference;
	}

	private static boolean startsOutpost(Village village) {
		return village.kind == VillageKind.OUTPOST && village.buildings.isEmpty() && village.constructionQueue.isEmpty();
	}

	public static List<Invalid> validateUpgrade(Village village, Building building, BuildingDefinition definition,
			Set<Pos> newFootprint, Pos entrance, Set<Pos> network, Collection<Village> allVillages) {
		return validateUpgrade(village, village, building, definition, newFootprint, entrance, network, allVillages);
	}

	public static List<Invalid> validateUpgrade(Village village, Village funds, Building building,
			BuildingDefinition definition, Set<Pos> newFootprint, Pos entrance, Set<Pos> network,
			Collection<Village> allVillages) {
		if (building.level() >= definition.levels().size()) {
			return List.of(Invalid.NOT_UPGRADABLE);
		}
		List<Invalid> problems = new ArrayList<>();
		Set<Pos> columns = Pos.columns(newFootprint);
		LevelDefinition next = definition.levels().get(building.level());

		if (village.constructionQueue.stream().anyMatch(j -> j.target.id() == building.id())) {
			problems.add(Invalid.BUSY);
		}
		int reach = definition.reach(village);
		if (newFootprint.stream().anyMatch(p -> p.horizontalDistance(village.centre) > reach)) {
			problems.add(Invalid.OUTSIDE_RADIUS);
		}
		if (village.constructionQueue.stream()
			.anyMatch(j -> j.target.id() != building.id() && overlaps(columns, j.target.footprint()))) {
			problems.add(Invalid.OVERLAPS_JOB);
		}
		if (next.requires().stream().anyMatch(r -> !r.isMet(village))) {
			problems.add(Invalid.REQUIREMENTS);
		}
		if (!Cost.canPayAll(next.cost(), funds)) {
			problems.add(Invalid.CANNOT_AFFORD);
		}
		if (village.buildings.stream().anyMatch(b -> b.id() != building.id() && overlaps(columns, b.footprint()))) {
			problems.add(Invalid.OVERLAPS_BUILDING);
		}
		if (!RoadNetwork.touches(entrance, network)) {
			problems.add(Invalid.NOT_ON_ROAD);
		}
		Set<Pos> grownColumns = new HashSet<>(columns);
		grownColumns.removeAll(Pos.columns(building.footprint()));
		if (containsCentre(grownColumns, definition.buffer(), village.centre)) {
			problems.add(Invalid.OVERLAPS_CENTRE);
		}
		if (overlapsOtherVillage(village, allVillages, newFootprint, definition.buffer())) {
			problems.add(Invalid.OTHER_VILLAGE);
		}
		return problems;
	}

	public static List<Invalid> validateThroat(Village own, Collection<Village> allVillages, RailNetwork rail,
			Set<Pos> throatColumns) {
		Set<Pos> columns = Pos.columns(throatColumns);
		List<Invalid> problems = new ArrayList<>();
		if (columns.isEmpty()) {
			return problems;
		}
		if (!throatBlockers(own, allVillages, columns).isEmpty()) {
			problems.add(Invalid.TRACKS_BLOCKED);
		}
		if (RailReservations.blocked(rail, columns, own.id, RailEdge.NONE)) {
			problems.add(Invalid.RAIL_RESERVED);
		}
		return problems;
	}

	private static boolean containsCentre(Set<Pos> columns, int buffer, Pos centre) {
		return columns.stream().anyMatch(c -> Math.abs(c.x() - centre.x()) <= buffer
			&& Math.abs(c.z() - centre.z()) <= buffer);
	}

	private static boolean overlaps(Set<Pos> columns, Set<Pos> other) {
		return other.stream().anyMatch(p -> columns.contains(new Pos(p.x(), 0, p.z())));
	}
}
