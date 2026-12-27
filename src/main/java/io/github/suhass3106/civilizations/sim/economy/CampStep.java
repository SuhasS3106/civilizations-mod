package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.Comparator;
import java.util.List;

public final class CampStep {
	static final int RICH_WOOD_PERCENT = 150;

	private CampStep() {
	}

	public static void daily(Village parent, Village outpost) {
		recruit(parent, outpost);
		run(outpost);
	}

	public static void run(Village outpost) {
		long amount = perDay(outpost);
		if (amount > 0) {
			outpost.buildings.stream().filter(building -> producesHere(outpost, building) && workersAt(outpost, building) > 0)
				.forEach(building -> outpost.workedBuildings.add(building.id()));
			outpost.stockpile.add(goodOf(outpost.resource), amount);
		}
	}

	private static boolean producesHere(Village outpost, Building building) {
		Effects effects = outpost.buildingEffects.get(building.id());
		return effects != null && goodOf(outpost.resource).equals(effects.produces());
	}

	public static long perDay(Village outpost) {
		Resource resource = outpost.resource;
		if (resource == null) {
			return 0;
		}
		long amount = 0;
		for (Building building : outpost.buildings) {
			Effects effects = outpost.buildingEffects.get(building.id());
			if (effects == null || effects.produces() == null || !effects.produces().equals(goodOf(resource))) {
				continue;
			}
			long workers = workersAt(outpost, building);
			long slots = Math.max(1, effects.jobSlots());
			amount += fullRate(resource, effects) * Math.min(workers, slots) / slots;
		}
		return amount;
	}

	public static int openPlaces(Village outpost) {
		long open = 0;
		for (Building building : outpost.buildings) {
			Effects effects = outpost.buildingEffects.get(building.id());
			if (effects != null && effects.produces() != null) {
				open += Math.max(0, effects.jobSlots() - workersAt(outpost, building));
			}
		}
		return (int) Math.min(open, Math.max(0, DailyStep.freeBeds(outpost)));
	}

	public static void recruit(Village parent, Village outpost) {
		for (Building building : outpost.buildings) {
			Effects effects = outpost.buildingEffects.get(building.id());
			if (effects == null || effects.produces() == null) {
				continue;
			}
			long open = Math.max(0, effects.jobSlots() - workersAt(outpost, building));
			long beds = Math.max(0, DailyStep.freeBeds(outpost));
			List<Citizen> idle = parent.citizens.stream()
				.filter(c -> c.livingAdult() && c.job == Job.IDLE)
				.sorted(Comparator.comparingInt(c -> c.id))
				.limit(Math.min(open, beds))
				.toList();
			for (Citizen c : idle) {
				parent.citizens.remove(c);
				Citizen moved = c.copyWithId(outpost.newId());
				moved.homeBuildingId = null;
				moved.workplaceId = null;
				moved.railEdgeId = null;
				moved.jobOverride = Job.CAMP_WORKER;
				moved.workplaceOverride = building.id();
				outpost.citizens.add(moved);
			}
		}
	}

	public static String goodOf(Resource resource) {
		return switch (resource) {
			case WOOD, RICH_WOOD -> Goods.WOOD;
			case ORE -> Goods.ORE;
			case COAL -> Goods.COAL;
			case OIL -> Goods.OIL;
		};
	}

	static long fullRate(Resource resource, Effects effects) {
		if (resource == Resource.RICH_WOOD) {
			return effects.producesPerDay() * RICH_WOOD_PERCENT / 100;
		}
		return effects.producesPerDay();
	}

	public static long workersAt(Village outpost, Building building) {
		return outpost.citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.CAMP_WORKER && c.workplaceOverride != null && c.workplaceOverride == building.id())
			.count();
	}
}
