package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CostTest {
	static BuildingDefinition townHall() {
		return new BuildingDefinition(Building.TOWN_HALL, "civic", List.of(
			new LevelDefinition("civilizations:town_hall/level_1", List.of(new CoinsCost(60)), List.of(),
				new Effects(0, 0, 0, 80, true, 0)),
			new LevelDefinition("civilizations:town_hall/level_2", List.of(new CoinsCost(120)),
				List.of(new BuildingCountRequirement(Building.HOUSE, 2)),
				new Effects(0, 0, 0, 96, false, 0))
		), 3);
	}

	private static Village village() {
		return new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	}

	private static void addHouse(Village v) {
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), false, 2, 0));
	}

	@Test
	void townHallCostsMatchSpec() {
		BuildingDefinition def = townHall();
		assertEquals(3, def.buffer());
		assertEquals(List.of(new CoinsCost(60)), def.levels().get(0).cost());
		assertEquals(80, def.levels().get(0).effects().buildRadius());
		assertEquals(List.of(new CoinsCost(120)), def.levels().get(1).cost());
		assertEquals(96, def.levels().get(1).effects().buildRadius());
	}

	@Test
	void coinsCostPaysFromTreasury() {
		Village v = village();
		v.treasury.deposit(60);
		CoinsCost cost = new CoinsCost(60);
		assertTrue(cost.canPay(v));
		cost.pay(v);
		assertEquals(0, v.treasury.balance());
		assertFalse(cost.canPay(v));
	}

	@Test
	void payingWithoutFundsThrows() {
		Village v = village();
		org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class, () -> new CoinsCost(1).pay(v));
		assertEquals(0, v.treasury.balance());
	}

	@Test
	void levelTwoNeedsTwoHouses() {
		Village v = village();
		Requirement twoHouses = townHall().levels().get(1).requires().get(0);
		addHouse(v);
		assertFalse(twoHouses.isMet(v));
		addHouse(v);
		assertTrue(twoHouses.isMet(v));
	}
}
