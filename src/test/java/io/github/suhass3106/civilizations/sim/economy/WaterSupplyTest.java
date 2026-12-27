package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WaterSupplyTest {
	private final CivWorldState state = new CivWorldState();

	private Village town(int people, String... buildings) {
		Village town = new Village(1, "Town", new Pos(0, 64, 0), 1L);
		town.stockpile.setCapacity(1500);
		for (int i = 0; i < people; i++) {
			town.citizens.add(new Citizen(town.newId(), "C" + i, false, false));
		}
		for (String building : buildings) {
			town.buildings.add(new Building(town.newId(), building, 1, town.centre, 0, Set.of(), 0, 0));
		}
		state.villages.add(town);
		return town;
	}

	@Test
	void waterDoesNotFillTheStockpile() {
		Village town = town(5, Building.TOWN_HALL, "civilizations:dock");
		for (int day = 0; day < 100; day++) {
			WaterSupply.daily(state);
		}
		assertTrue(town.stockpile.count(Goods.WATER) <= WaterSupply.TRAIN_BATCH + WaterSupply.demand(town));
		assertEquals(0, town.stockpile.add(Goods.WOOD, 1400));
	}

	@Test
	void aFullReserveStillHasATrainLoadForAnotherTown() {
		Village town = town(5, Building.TOWN_HALL);
		for (int day = 0; day < 10; day++) {
			WaterSupply.daily(state);
		}
		assertEquals(WaterSupply.TRAIN_BATCH, town.stockpile.count(Goods.WATER));
	}

	@Test
	void anOilWellGivesNoWater() {
		assertEquals(WaterSupply.WELL_OUTPUT, WaterSupply.localSupply(town(5, Building.TOWN_HALL, "civilizations:oil_well")));
	}
}
