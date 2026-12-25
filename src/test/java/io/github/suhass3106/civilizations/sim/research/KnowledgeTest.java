package io.github.suhass3106.civilizations.sim.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import org.junit.jupiter.api.Test;

class KnowledgeTest {
	private final ResearchScene scene = new ResearchScene();
	private final Kingdom kingdom = scene.kingdom("Arden");

	@Test
	void secondBuildingOfOneTypeCountsHalf() {
		scene.build(kingdom, Building.HOUSE, 1);
		scene.build(kingdom, Building.HOUSE, 3);
		scene.build(kingdom, Building.HOUSE, 2);
		assertEquals(3 + 2 / 2.0 + 1 / 3.0, Knowledge.of(scene.state, kingdom), 1e-9);
		scene.build(kingdom, Building.WAREHOUSE, 2);
		assertEquals(6 + 1 / 3.0, Knowledge.of(scene.state, kingdom), 1e-9);
	}

	@Test
	void hundredHousesOfLevelOneGiveLessThanSix() {
		for (int i = 0; i < 100; i++) {
			scene.build(kingdom, Building.HOUSE, 1);
		}
		assertTrue(Knowledge.of(scene.state, kingdom) < 6);
	}

	@Test
	void capturedSettlementCountsWhenApprovalIsGood() {
		Village captured = scene.scene.village(kingdom, 5);
		captured.buildings.add(scene.build(scene.kingdom("Brenn"), Building.HOUSE, 2));
		scene.state.military.captured.add(captured.id);
		captured.approval.set(49);
		assertEquals(0, Knowledge.of(scene.state, kingdom));
		captured.approval.set(50);
		assertEquals(2, Knowledge.of(scene.state, kingdom));
	}

	@Test
	void destroyedBuildingDoesNotCount() {
		Building house = scene.build(kingdom, Building.HOUSE, 2);
		scene.scene.capital(kingdom).buildings.remove(house);
		assertEquals(0, Knowledge.of(scene.state, kingdom));
	}

	@Test
	void universityContinuesTheLevelsOfTheLibrary() {
		scene.build(kingdom, Knowledge.LIBRARY, 3);
		assertEquals(3, Knowledge.libraryLevel(scene.state, kingdom));
		scene.build(kingdom, "civilizations:university", 2);
		assertEquals(5, Knowledge.libraryLevel(scene.state, kingdom));
		assertEquals(9, Knowledge.libraryLevel("civilizations:laboratory", 3));
		assertEquals(0, Knowledge.libraryLevel(Building.HOUSE, 3));
	}

	@Test
	void playerIsSentToTheLibraryForItsFiveLevels() {
		for (int level = 1; level <= Knowledge.HIGHEST_LIBRARY; level++) {
			assertEquals(Knowledge.LIBRARY, Knowledge.ladderBuilding(level));
			assertEquals(level, Knowledge.ladderLevel(level));
		}
		assertEquals("civilizations:university", Knowledge.ladderBuilding(6));
		assertEquals(3, Knowledge.ladderLevel(6));
	}
}
