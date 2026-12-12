package io.github.suhass3106.civilizations.sim;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Homes {
	private Homes() {
	}

	public static void assign(Village village) {
		Map<Integer, Integer> beds = new HashMap<>();
		village.buildings.forEach(b -> beds.put(b.id(), b.beds()));
		List<Citizen> byId = village.citizens.stream().sorted(Comparator.comparingInt(c -> c.id)).toList();
		Map<Integer, Integer> residents = new HashMap<>();
		for (Citizen c : byId) {
			if (c.dead || c.homeBuildingId == null || !beds.containsKey(c.homeBuildingId)) {
				c.homeBuildingId = null;
				continue;
			}
			int count = residents.merge(c.homeBuildingId, 1, Integer::sum);
			if (count > beds.get(c.homeBuildingId)) {
				c.homeBuildingId = null;
			}
		}
		residents.clear();
		byId.stream().filter(c -> c.homeBuildingId != null)
			.forEach(c -> residents.merge(c.homeBuildingId, 1, Integer::sum));
		List<Integer> houses = village.buildings.stream().map(Building::id).sorted().toList();
		for (Citizen c : byId) {
			if (c.dead || c.homeBuildingId != null) {
				continue;
			}
			for (int id : houses) {
				if (beds.get(id) - residents.getOrDefault(id, 0) > 0) {
					c.homeBuildingId = id;
					residents.merge(id, 1, Integer::sum);
					break;
				}
			}
		}
	}
}
