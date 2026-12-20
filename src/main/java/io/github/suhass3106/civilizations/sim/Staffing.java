package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Staffing {
	private Staffing() {
	}

	public static void assign(Village village) {
		Set<Integer> buildingIds = new HashSet<>();
		Map<Integer, Integer> staffNeeded = new HashMap<>();
		for (Building b : village.buildings) {
			buildingIds.add(b.id());
			int need = needed(village, b.id());
			if (need > 0) {
				staffNeeded.put(b.id(), need);
			}
		}

		for (Citizen c : village.citizens) {
			c.workplaceId = null;
			if (c.workplaceOverride != null && !buildingIds.contains(c.workplaceOverride)) {
				c.workplaceOverride = null;
			}
		}

		List<Citizen> staff = village.citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.STAFF)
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
			.filter(c -> c.livingAdult() && c.job == Job.STAFF && !c.striking
				&& Integer.valueOf(buildingId).equals(c.workplaceId))
			.count();
	}

	public static int required(Village village) {
		return village.buildings.stream().mapToInt(b -> needed(village, b.id())).sum();
	}

	public static double ratio(Village village, int buildingId) {
		int need = needed(village, buildingId);
		if (need <= 0) {
			return 1.0;
		}
		return Math.min(1.0, (double) working(village, buildingId) / need);
	}

	private static int needed(Village village, int buildingId) {
		Effects effects = village.buildingEffects.get(buildingId);
		return effects == null ? 0 : Math.max(0, effects.staff());
	}
}
