package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.List;

public final class DailyStep {
	private DailyStep() {
	}

	public static void run(Village village, SimConfig config, NameGenerator names) {
		village.treasury.deposit(Taxes.daily(village, config));
		village.treasury.deposit(config.tradeLevyPerTrader() * count(village, Job.TRADER));

		long employed = village.citizens.stream().filter(c -> c.livingAdult() && c.employed()).count();
		long upkeepBuildings = village.buildings.stream().filter(b -> !b.legacy()).count();
		village.treasury.withdrawUpTo(employed * config.wagePerEmployed() + upkeepBuildings * config.upkeepPerBuilding());

		long production = foodProduction(village, config);
		long consumption = foodConsumption(village, config);
		village.food = Math.max(0, village.food + production - consumption);

		if (village.approval.value() >= config.emigrationThreshold() && freeBeds(village) > 0 && production > consumption) {
			int id = village.newId();
			String name = names.forCitizen(id);
			village.citizens.add(new Citizen(id, name, false, false));
			village.log(name + " arrived");
		}

		applyApprovalConsequences(village, config);
		growChildren(village);
		village.approval.decayEvents();
		Homes.assign(village);
		JobAssigner.assign(village);
	}

	private static void growChildren(Village village) {
		for (Citizen c : village.citizens) {
			if (!c.dead && c.child && --c.childDaysLeft <= 0) {
				c.child = false;
				c.childDaysLeft = 0;
			}
		}
	}

	public static long foodProduction(Village village, SimConfig config) {
		long farmersLeft = count(village, Job.FARMER);
		long production = 0;
		List<Building> byId = village.buildings.stream().sorted(Comparator.comparingInt(Building::id)).toList();
		for (Building building : byId) {
			Effects effects = village.buildingEffects.get(building.id());
			if (effects == null || effects.foodPerDay() <= 0) {
				continue;
			}
			long slots = Math.max(1, effects.jobSlots());
			long filled = Math.min(farmersLeft, slots);
			farmersLeft -= filled;
			production += effects.foodPerDay() * filled / slots;
		}
		return production;
	}

	public static long foodConsumption(Village village, SimConfig config) {
		return village.citizens.stream().filter(c -> !c.dead).count() * config.foodPerCitizen();
	}

	private static long freeBeds(Village village) {
		long beds = village.buildings.stream().mapToLong(Building::beds).sum();
		return beds - village.citizens.stream().filter(c -> !c.dead).count();
	}

	private static long count(Village village, Job job) {
		return village.citizens.stream().filter(c -> c.livingAdult() && c.job == job && !c.striking).count();
	}

	private static void applyApprovalConsequences(Village village, SimConfig config) {
		long strikersBefore = village.citizens.stream().filter(c -> c.striking).count();
		village.citizens.forEach(c -> c.striking = false);
		double approval = village.approval.value();
		if (approval < config.strikeThreshold()) {
			List<Citizen> employed = village.citizens.stream()
				.filter(c -> c.livingAdult() && c.employed())
				.sorted(Comparator.comparingInt((Citizen c) -> c.id).reversed())
				.toList();
			long strikers = (long) Math.ceil(employed.size() * config.strikeFraction());
			employed.stream().limit(strikers).forEach(c -> c.striking = true);
		}
		long strikersAfter = village.citizens.stream().filter(c -> c.striking).count();
		if (strikersBefore == 0 && strikersAfter > 0) {
			village.log("strike: " + strikersAfter + " citizens");
		} else if (strikersBefore > 0 && strikersAfter == 0) {
			village.log("strike ended");
		}
		if (approval < config.emigrationThreshold()) {
			village.citizens.stream()
				.filter(c -> !c.dead)
				.max(Comparator.comparingInt(c -> c.id))
				.ifPresent(c -> {
					village.log(c.name + " left");
					village.citizens.remove(c);
				});
		}
	}
}
