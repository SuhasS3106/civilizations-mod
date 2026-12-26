package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobTargets;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.EnumMap;
import java.util.Map;

public final class KingWork {
	static final double FOOD_MARGIN = 1.2;
	static final int SHORT_FOOD_DAYS = 3;
	static final int PEOPLE_PER_GUARD = 10;
	static final int FIRST_BUILDERS = 2;
	static final int CAPITAL_BUILDERS = 6;
	static final int TOWN_BUILDERS = 2;

	private KingWork() {
	}

	public static EnumMap<Job, Integer> targets(Village village, SimConfig config, boolean capital) {
		return targets(village, config, capital, 0);
	}

	public static EnumMap<Job, Integer> targets(Village village, SimConfig config, boolean capital, int campPlaces) {
		return targets(village, config, capital, campPlaces, FIRST_BUILDERS);
	}

	static EnumMap<Job, Integer> targets(Village village, SimConfig config, boolean capital, int campPlaces,
			int wantedFirstBuilders) {
		int left = JobTargets.free(village);
		EnumMap<Job, Integer> targets = new EnumMap<>(Job.class);
		left -= put(targets, Job.FARMER, farmers(village, config), left);
		int firstBuilders = Math.min(wantedFirstBuilders, left);
		left -= firstBuilders;
		left -= put(targets, Job.GUARD, guards(village), left);
		left -= put(targets, Job.STAFF, Staffing.required(village), left);
		int gunsmiths = Staffing.gunsmithPlaces(village);
		if (gunsmiths > 0) {
			left -= put(targets, Job.GUNSMITH, gunsmiths, left);
		}
		left -= Math.min(campPlaces, left);
		put(targets, Job.BUILDER, capital ? CAPITAL_BUILDERS : TOWN_BUILDERS, firstBuilders + left);
		return targets;
	}

	static boolean differ(Village village, Map<Job, Integer> targets) {
		return targets.entrySet().stream()
			.anyMatch(e -> !e.getValue().equals(village.jobTargets.getOrDefault(e.getKey(), 0)));
	}

	private static int put(EnumMap<Job, Integer> targets, Job job, int wanted, int left) {
		int given = Math.min(wanted, left);
		targets.put(job, given);
		return given;
	}

	private static int farmers(Village village, SimConfig config) {
		int slots = village.buildings.stream().filter(b -> growsFood(village, b)).mapToInt(b -> slots(village, b)).sum();
		int working = foodIsShort(village, config) ? slots : enoughFarmers(village, config, slots);
		return working == 0 ? 0 : working + strikingFarmers(village);
	}

	private static int enoughFarmers(Village village, SimConfig config, int slots) {
		double wanted = FOOD_MARGIN * DailyStep.foodConsumption(village, config);
		int farmers = 0;
		while (farmers < slots && DailyStep.foodProduction(village, farmers) < wanted) {
			farmers++;
		}
		return farmers;
	}

	private static boolean foodIsShort(Village village, SimConfig config) {
		return village.food < SHORT_FOOD_DAYS * DailyStep.foodConsumption(village, config);
	}

	private static int strikingFarmers(Village village) {
		return (int) village.citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.FARMER && c.striking)
			.count();
	}

	private static boolean growsFood(Village village, Building building) {
		return village.buildingEffects.containsKey(building.id())
			&& village.buildingEffects.get(building.id()).foodPerDay() > 0;
	}

	private static int slots(Village village, Building building) {
		return Math.max(1, village.buildingEffects.get(building.id()).jobSlots());
	}

	private static int guards(Village village) {
		int living = (int) village.citizens.stream().filter(c -> !c.dead).count();
		return Math.ceilDiv(living, PEOPLE_PER_GUARD);
	}
}
