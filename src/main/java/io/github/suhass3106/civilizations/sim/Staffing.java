package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

public final class Staffing {
	private Staffing() {
	}

	public static void assign(Village village) {
		Set<Integer> buildingIds = village.buildings.stream().map(Building::id).collect(Collectors.toSet());
		for (Citizen c : village.citizens) {
			c.workplaceId = null;
			if (c.workplaceOverride != null && !buildingIds.contains(c.workplaceOverride)) {
				c.workplaceOverride = null;
			}
		}
		assign(village, Job.STAFF, Effects::staff);
		assign(village, Job.GUNSMITH, Effects::gunsmiths);
	}

	private static void assign(Village village, Job job, ToIntFunction<Effects> places) {
		Map<Integer, Integer> staffNeeded = new HashMap<>();
		for (Building b : village.buildings) {
			int need = needed(village, b.id(), places);
			if (need > 0) {
				staffNeeded.put(b.id(), need);
			}
		}

		List<Citizen> staff = village.citizens.stream()
			.filter(c -> c.livingAdult() && c.job == job)
			.sorted(Comparator.comparing((Citizen c) -> c.striking).thenComparingInt(c -> c.id))
			.toList();

		Map<Integer, Integer> assigned = new HashMap<>();
		for (Citizen c : staff) {
			if (c.workplaceOverride != null && staffNeeded.containsKey(c.workplaceOverride)) {
				c.workplaceId = c.workplaceOverride;
				assigned.merge(c.workplaceOverride, 1, Integer::sum);
			}
		}

		List<Building> buildings = village.buildings.stream()
			.filter(b -> staffNeeded.containsKey(b.id()))
			.sorted(Comparator.comparingInt(Building::id))
			.toList();

		for (Citizen c : staff) {
			if (c.workplaceId != null) {
				continue;
			}
			Building best = null;
			double bestRatio = Double.MAX_VALUE;
			for (Building b : buildings) {
				int need = staffNeeded.get(b.id());
				int have = assigned.getOrDefault(b.id(), 0);
				if (have >= need) {
					continue;
				}
				double r = (double) have / need;
				if (r < bestRatio) {
					bestRatio = r;
					best = b;
				}
			}
			if (best != null) {
				c.workplaceId = best.id();
				assigned.merge(best.id(), 1, Integer::sum);
			}
		}
	}

	public static int working(Village village, int buildingId) {
		return (int) village.citizens.stream()
			.filter(c -> c.livingAdult() && (c.job == Job.STAFF || c.job == Job.GUNSMITH) && !c.striking
				&& Integer.valueOf(buildingId).equals(c.workplaceId))
			.count();
	}

	public static int required(Village village) {
		return places(village, Effects::staff);
	}

	public static int gunsmithPlaces(Village village) {
		return places(village, Effects::gunsmiths);
	}

	private static int places(Village village, ToIntFunction<Effects> places) {
		return village.buildings.stream().mapToInt(b -> needed(village, b.id(), places)).sum();
	}

	public static double ratio(Village village, int buildingId) {
		int need = needed(village, buildingId, Effects::workers);
		if (need <= 0) {
			return 1.0;
		}
		return Math.min(1.0, (double) working(village, buildingId) / need);
	}

	private static int needed(Village village, int buildingId, ToIntFunction<Effects> places) {
		Effects effects = village.buildingEffects.get(buildingId);
		return effects == null ? 0 : Math.max(0, places.applyAsInt(effects));
	}
}
