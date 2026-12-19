package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class BuildingTest {
	private static Building building(String definitionId) {
		return new Building(1, definitionId, 1, new Pos(0, 64, 0), 0, Set.of(), false, 0, 0);
	}

	@Test
	void smallAndLargeFieldsAreFields() {
		assertTrue(building(Building.WHEAT_FIELD).isField());
		assertTrue(building("civilizations:large_field").isField());
		assertFalse(building(Building.HOUSE).isField());
	}
}
