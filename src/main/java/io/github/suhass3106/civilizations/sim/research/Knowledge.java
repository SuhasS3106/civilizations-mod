package io.github.suhass3106.civilizations.sim.research;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

public final class Knowledge {
	public static final double GOOD_APPROVAL = 50;
	public static final String LIBRARY = "civilizations:library";
	public static final int HIGHEST_LIBRARY = 5;
	private static final int LEVELS = 3;
	private static final List<String> LADDER =
		List.of(LIBRARY, "civilizations:university", "civilizations:laboratory");

	private Knowledge() {
	}

	public static double of(CivWorldState state, Kingdom kingdom) {
		Map<String, List<Integer>> levels = new TreeMap<>();
		buildings(state, kingdom).forEach(building ->
			levels.computeIfAbsent(building.definitionId(), id -> new ArrayList<>()).add(building.level()));
		double knowledge = 0;
		for (List<Integer> ofOneType : levels.values()) {
			ofOneType.sort(Collections.reverseOrder());
			for (int i = 0; i < ofOneType.size(); i++) {
				knowledge += (double) ofOneType.get(i) / (i + 1);
			}
		}
		return knowledge;
	}

	public static int level(CivWorldState state, Kingdom kingdom, String definitionId) {
		return buildings(state, kingdom).filter(b -> b.definitionId().equals(definitionId)).mapToInt(Building::level)
			.max().orElse(0);
	}

	public static int libraryLevel(CivWorldState state, Kingdom kingdom) {
		return buildings(state, kingdom).mapToInt(b -> libraryLevel(b.definitionId(), b.level())).max().orElse(0);
	}

	public static int libraryLevel(String definitionId, int level) {
		int rung = LADDER.indexOf(definitionId);
		return rung < 0 ? 0 : rung * LEVELS + level;
	}

	public static String ladderBuilding(int libraryLevel) {
		return libraryLevel <= HIGHEST_LIBRARY ? LIBRARY : LADDER.get(Math.clamp((libraryLevel - 1) / LEVELS, 0, LADDER.size() - 1));
	}

	public static int ladderLevel(int libraryLevel) {
		return libraryLevel <= HIGHEST_LIBRARY ? libraryLevel : (libraryLevel - 1) % LEVELS + 1;
	}

	private static Stream<Building> buildings(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream()
			.flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> counts(state, village))
			.flatMap(village -> village.buildings.stream());
	}

	private static boolean counts(CivWorldState state, Village village) {
		return !state.military.captured.contains(village.id) || village.approval.value() >= GOOD_APPROVAL;
	}
}
