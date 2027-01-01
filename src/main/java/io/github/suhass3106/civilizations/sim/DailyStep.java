package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import io.github.suhass3106.civilizations.sim.economy.FactoryStep;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.sim.economy.RecipeStep;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.growth.Need;
import java.util.Comparator;
import java.util.List;

public final class DailyStep {
	private DailyStep() {
	}

	public static void run(Village village, SimConfig config, NameGenerator names, long day) {
		run(village, village, config, names, day);
	}

	public static void run(Village village, Village funds, SimConfig config, NameGenerator names, long day) {
		run(village, funds, config, names, day, false);
	}

	public static void run(Village village, Village funds, SimConfig config, NameGenerator names, long day,
			boolean servicesMissing) {
		run(village, funds, config, names, day, servicesMissing, EnergySources.WOOD_ONLY);
	}

	public static void run(Village village, Village funds, SimConfig config, NameGenerator names, long day,
			boolean servicesMissing, EnergySources energySources) {
		DayAccount account = DailyAccount.compute(village, funds.treasury.balance(), config, day);
		funds.treasury.deposit(account.taxes());
		funds.treasury.deposit(account.levy());
		funds.treasury.withdrawUpTo(account.paid());
		village.recordDay(account);

		long production = account.foodProduced();
		long consumption = account.foodEaten();
		village.food = Math.max(0, village.food + production - consumption);
		Power.daily(village, energySources);
		FactoryStep.run(village, config.refineryWoodReserve(), energySources);
		RecipeStep.run(village, energySources);

		boolean civilians = village.kind.has(VillageKind.Trait.HAS_CIVILIANS);
		if (civilians) {
			settlementRules(village, config, names, production > consumption);
		} else {
			village.approval.set(funds.approval.value());
		}
		growChildren(village);
		village.approval.decayEvents();
		Homes.assign(village);
		JobAssigner.assign(village);
		if (village.growthJobId != null && village.constructionQueue.stream().noneMatch(j -> j.id == village.growthJobId)) {
			village.growthJobId = null;
		}
		village.need = civilians ? need(village, config, servicesMissing) : null;
	}

	private static Need need(Village village, SimConfig config, boolean servicesMissing) {
		Need own = GrowthNeeds.need(village, config, servicesMissing).orElse(null);
		boolean kingFirst = village.need != null && village.need.fromTheKing && own != Need.FOOD;
		return kingFirst ? village.need : own;
	}

	private static void settlementRules(Village village, SimConfig config, NameGenerator names, boolean foodSurplus) {
		if (village.approval.value() >= config.emigrationThreshold() && freeBeds(village) > 0 && foodSurplus) {
			int id = village.newId();
			String name = names.forCitizen(id);
			village.citizens.add(new Citizen(id, name, false, false));
			village.log(name + " arrived");
		}
		applyApprovalConsequences(village, config);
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
		return foodProduction(village, count(village, Job.FARMER));
	}

	public static long foodProduction(Village village, long farmers) {
		long farmersLeft = farmers;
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

	public static long freeBeds(Village village) {
		long beds = village.buildings.stream().mapToLong(Building::beds).sum();
		return beds - village.citizens.stream().filter(c -> !c.dead).count();
	}

	static long count(Village village, Job job) {
		return village.citizens.stream().filter(c -> c.livingAdult() && c.job == job && !c.striking).count();
	}

	private static void applyApprovalConsequences(Village village, SimConfig config) {
		long strikersBefore = village.citizens.stream().filter(c -> c.striking).count();
		village.citizens.forEach(c -> c.striking = false);
		double approval = village.approval.value();
		if (approval < config.strikeThreshold()) {
			List<Citizen> employed = village.citizens.stream()
				.filter(c -> c.civilianAdult() && c.employed())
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
