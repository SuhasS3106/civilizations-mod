package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BuildingChangesTest {
	private static Building building(int id, String definition, int level) {
		return new Building(id, definition, level, new Pos(0, 64, 0), 0, Set.of(), false, 0, 0);
	}

	@Test
	void finishedUpgradedDemolished() {
		Map<Integer, BuildingChanges.Seen> before = Map.of(
			1, new BuildingChanges.Seen(Building.HOUSE, 1),
			2, new BuildingChanges.Seen(Building.TOWN_HALL, 1));
		List<Building> after = List.of(building(2, Building.TOWN_HALL, 2), building(3, Building.WHEAT_FIELD, 1));
		assertEquals(List.of(
			new BuildingChanges.Change(1, Building.HOUSE, 1, BuildingChanges.Kind.DEMOLISHED),
			new BuildingChanges.Change(2, Building.TOWN_HALL, 2, BuildingChanges.Kind.UPGRADED),
			new BuildingChanges.Change(3, Building.WHEAT_FIELD, 1, BuildingChanges.Kind.FINISHED)),
			BuildingChanges.between(before, after));
	}
}
