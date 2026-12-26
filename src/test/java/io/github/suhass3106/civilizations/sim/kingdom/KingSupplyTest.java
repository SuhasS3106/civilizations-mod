package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingSupplyTest {
	private static final long CAPACITY = 1000;

	private final CivWorldState state = new CivWorldState();
	private final Kingdom kingdom = new Kingdom(1);
	private final Village capital = village(1);
	private final Village town = village(2);

	KingSupplyTest() {
		kingdom.capitalId = capital.id;
		state.kingdoms.add(kingdom);
	}

	private Village village(int id) {
		Village village = new Village(id, "Town " + id, new Pos(id * 200, 64, 0), id);
		village.stockpile.setCapacity(CAPACITY);
		state.villages.add(village);
		kingdom.villageIds.add(id);
		return village;
	}

	private void nextDay() {
		KingOrders.daily(state, 1, SimConfig.defaults(), KingdomSettings.defaults());
	}

	private static long wood(Village village) {
		return village.stockpile.count(Goods.WOOD);
	}

	@Test
	void townSendsItsSpareWoodToTheCapital() {
		town.stockpile.add(Goods.WOOD, 400);
		nextDay();
		assertEquals(KingSupply.WOOD_OF_A_TOWN_IN_A_DAY, wood(capital));
		assertEquals(400, wood(capital) + wood(town));
	}

	@Test
	void townKeepsWoodForItself() {
		town.stockpile.add(Goods.WOOD, KingSupply.WOOD_KEPT_BY_A_TOWN + 5);
		nextDay();
		assertEquals(5, wood(capital));
		nextDay();
		assertEquals(5, wood(capital));
	}

	@Test
	void capitalTakesWoodUntilHalfOfItsStorage() {
		town.stockpile.add(Goods.WOOD, 400);
		capital.stockpile.add(Goods.WOOD, CAPACITY / 2 - 3);
		nextDay();
		assertEquals(CAPACITY / 2, wood(capital));
		assertEquals(397, wood(town));
	}

	@Test
	void fullCapitalLosesNoWood() {
		town.stockpile.add(Goods.WOOD, 400);
		capital.stockpile.add(Goods.ORE, CAPACITY - 2);
		nextDay();
		assertEquals(2, wood(capital));
		assertEquals(398, wood(town));
	}

	@Test
	void outpostSendsNothing() {
		town.kind = VillageKind.OUTPOST;
		town.stockpile.add(Goods.WOOD, 400);
		nextDay();
		assertEquals(0, wood(capital));
	}

	@Test
	void settlementOfAPlayerKeepsItsWood() {
		kingdom.rulers.add(new PlayerRef(new UUID(1, 2)));
		town.stockpile.add(Goods.WOOD, 400);
		nextDay();
		assertEquals(0, wood(capital));
	}
}
