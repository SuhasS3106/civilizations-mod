package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PlacementValidator {
	public enum Invalid {
		OUTSIDE_RADIUS,
		OVERLAPS_JOB,
		REQUIREMENTS,
		NOT_ON_ROAD,
		OVERLAPS_BUILDING
	}

	private PlacementValidator() {
	}

	public static List<Invalid> validate(Village village, LevelDefinition level, Set<Pos> footprint, Pos entrance,
			Set<Pos> network, boolean demolishConfirmed) {
		List<Invalid> problems = new ArrayList<>();
		Set<Pos> columns = columns(footprint);

		if (footprint.stream().anyMatch(p -> p.horizontalDistance(village.centre) > village.buildRadius)) {
			problems.add(Invalid.OUTSIDE_RADIUS);
		}
		if (village.constructionQueue.stream().anyMatch(j -> overlaps(columns, j.target.footprint()))) {
			problems.add(Invalid.OVERLAPS_JOB);
		}
		if (level.requires().stream().anyMatch(r -> !r.isMet(village))) {
			problems.add(Invalid.REQUIREMENTS);
		}
		if (!RoadNetwork.touches(entrance, network)) {
			problems.add(Invalid.NOT_ON_ROAD);
		}
		if (!demolishConfirmed && village.buildings.stream().anyMatch(b -> overlaps(columns, b.footprint()))) {
			problems.add(Invalid.OVERLAPS_BUILDING);
		}
		return problems;
	}

	private static boolean overlaps(Set<Pos> columns, Set<Pos> other) {
		return other.stream().anyMatch(p -> columns.contains(new Pos(p.x(), 0, p.z())));
	}

	private static Set<Pos> columns(Set<Pos> footprint) {
		Set<Pos> columns = new HashSet<>();
		footprint.forEach(p -> columns.add(new Pos(p.x(), 0, p.z())));
		return columns;
	}
}
