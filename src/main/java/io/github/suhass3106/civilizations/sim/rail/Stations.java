package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.List;
import java.util.Set;

public final class Stations {
	private Stations() {
	}

	public static boolean has(Village village, Stop stop) {
		return village.buildings.stream().anyMatch(building -> stops(village, building.id()).contains(stop));
	}

	public static List<Building> in(Village village) {
		return village.buildings.stream().filter(building -> !stops(village, building.id()).isEmpty()).toList();
	}

	public static Set<Stop> stops(Village village, int buildingId) {
		return village.buildingEffects.getOrDefault(buildingId, Effects.NONE).stops();
	}
}
