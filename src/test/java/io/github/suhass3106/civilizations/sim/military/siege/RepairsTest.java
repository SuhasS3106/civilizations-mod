package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.siege.Repairs.Result;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RepairsTest {
	private static final int FARM = 500;
	private static final Effects FARMING = new Effects(0, 2, 12, 0, false, 0);
	private static final List<Cost> PRICE = List.of(new CoinsCost(10));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Village town = scene.capital(scene.kingdom("Arden", 20));
	private final StructureId farm = StructureId.building(town.id, FARM);
	private final double full = StructureHealth.BUILDING_HEALTH_FOR_A_COLUMN;

	@BeforeEach
	void aFarmAndMoney() {
		Pos place = new Pos(0, 64, 0);
		town.buildings.add(new Building(FARM, Building.WHEAT_FIELD, 1, place, 0, Set.of(place), 0, 2));
		town.buildingEffects.put(FARM, FARMING);
		town.treasury.deposit(1000);
	}

	private StructureDamage damage() {
		return state.military.records.siegeDamage.structures.get(farm);
	}

	@Test
	void theTownPaysOneTime() {
		StructureHealth.damage(state, farm, full * 0.3);
		long before = town.treasury.balance();
		assertEquals(Result.STARTED, Repairs.start(state, town, farm, PRICE));
		assertEquals(Result.ALREADY_REPAIRING, Repairs.start(state, town, farm, PRICE));
		assertEquals(before - 10, town.treasury.balance());
	}

	@Test
	void aWholeBuildingNeedsNoRepair() {
		assertEquals(Result.NOT_DAMAGED, Repairs.start(state, town, farm, PRICE));
	}

	@Test
	void aBuildingOfADifferentTownIsRefused() {
		StructureHealth.damage(state, farm, full * 0.3);
		Village other = scene.capital(scene.kingdom("Brill", 4));
		assertEquals(Result.NOT_DAMAGED, Repairs.start(state, other, farm, PRICE));
		assertFalse(damage().repairing());
	}

	@Test
	void noRepairInASiege() {
		StructureHealth.damage(state, farm, full * 0.3);
		state.military.records.sieges.put(town.id, new Siege(town.id, 99, 1, 5));
		assertEquals(Result.UNDER_SIEGE, Repairs.start(state, town, farm, PRICE));
	}

	@Test
	void missingGoodsStartNothing() {
		StructureHealth.damage(state, farm, full * 0.3);
		long before = town.treasury.balance();
		assertEquals(Result.MISSING_GOODS, Repairs.start(state, town, farm, List.of(new CoinsCost(before + 1))));
		assertEquals(before, town.treasury.balance());
		assertFalse(damage().repairing());
	}

	@Test
	void newDamageStopsTheRepair() {
		StructureHealth.damage(state, farm, full * 0.3);
		Repairs.start(state, town, farm, PRICE);
		assertTrue(damage().repairing());
		StructureHealth.damage(state, farm, full * 0.1);
		assertFalse(damage().repairing());
	}

	@Test
	void noFreeRepair() {
		StructureHealth.damage(state, farm, full * 0.3);
		double lost = damage().lost();
		for (int day = 0; day < 10; day++) {
			StructureHealth.daily(state);
		}
		assertEquals(lost, damage().lost());
	}

	@Test
	void aFinishedRepairStartsTheWork() {
		StructureHealth.damage(state, farm, full * 0.3);
		assertEquals(0, town.buildingEffects.get(FARM).foodPerDay());
		StructureHealth.finish(state, damage());
		assertEquals(FARMING, town.buildingEffects.get(FARM));
		assertFalse(state.military.records.siegeDamage.structures.containsKey(farm));
	}
}
