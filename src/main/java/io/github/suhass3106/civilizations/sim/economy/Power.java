package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class Power {
	public enum Problem {
		NO_STAFF,
		NO_ENERGY
	}

	private Power() {
	}

	public static void daily(Village village, EnergySources sources) {
		village.poweredBuildings.clear();
		List<Building> users = village.buildings.stream()
			.filter(building -> needs(village, building) > 0 && hasStaff(village, building))
			.sorted(Comparator.comparingInt(Building::id)).toList();
		for (Building building : users) {
			long needed = needs(village, building);
			Energy.burn(village, sources, needed);
			if (village.energy >= needed) {
				village.energy -= needed;
				village.poweredBuildings.add(building.id());
			}
		}
	}

	public static boolean isOn(Village village, Building building) {
		return problem(village, building).isEmpty();
	}

	public static Optional<Problem> problem(Village village, Building building) {
		if (needs(village, building) <= 0) {
			return Optional.empty();
		}
		if (!hasStaff(village, building)) {
			return Optional.of(Problem.NO_STAFF);
		}
		return village.poweredBuildings.contains(building.id()) ? Optional.empty() : Optional.of(Problem.NO_ENERGY);
	}

	private static boolean hasStaff(Village village, Building building) {
		return Staffing.ratio(village, building.id()) > 0;
	}

	private static long needs(Village village, Building building) {
		return village.buildingEffects.getOrDefault(building.id(), Effects.NONE).works().energyPerDay();
	}
}
