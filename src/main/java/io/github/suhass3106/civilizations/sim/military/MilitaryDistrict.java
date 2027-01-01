package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Set;

public final class MilitaryDistrict {
	public static final Set<String> PARTS = Set.of(
		"civilizations:army_camp",
		"civilizations:field_camp",
		"civilizations:hospital",
		"civilizations:supply_depot",
		"civilizations:arsenal",
		"civilizations:siege_workshop",
		"civilizations:rail_depot"
	);
	private static final int MINIMUM_PARTS = 3;

	private MilitaryDistrict() {
	}

	public static int distinctParts(Village village) {
		return (int) village.buildings.stream()
			.map(Building::definitionId)
			.filter(PARTS::contains)
			.distinct()
			.count();
	}

	public static boolean isDistrict(Village village) {
		return distinctParts(village) >= MINIMUM_PARTS;
	}

	public static double trainingBonus(Village village) {
		int parts = distinctParts(village);
		return parts >= MINIMUM_PARTS ? 1.0 + 0.1 * (parts - MINIMUM_PARTS + 1) : 1.0;
	}

	public static double healingBonus(Village village) {
		return isDistrict(village) ? 1.25 : 1.0;
	}
}
