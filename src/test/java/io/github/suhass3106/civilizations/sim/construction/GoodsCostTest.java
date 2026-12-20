package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.List;
import org.junit.jupiter.api.Test;

class GoodsCostTest {
	private static Village village() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		v.treasury.deposit(100);
		v.stockpile.add(Goods.WOOD, 100);
		return v;
	}

	@Test
	void goodsCostIsPaidFromTheStockpile() {
		Village v = village();
		GoodsCost cost = new GoodsCost(Goods.WOOD, 60);
		assertTrue(cost.canPay(v));
		cost.pay(v);
		assertEquals(40, v.stockpile.count(Goods.WOOD));
		assertEquals(100, v.treasury.balance());
	}

	@Test
	void payingMoreThanTheStockpileThrows() {
		Village v = village();
		assertThrows(IllegalStateException.class, () -> new GoodsCost(Goods.WOOD, 101).pay(v));
		assertEquals(100, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void coinsAndGoodsReportWhatIsAvailable() {
		Village v = village();
		assertEquals(100, new CoinsCost(10).available(v));
		assertEquals(100, new GoodsCost(Goods.WOOD, 10).available(v));
		assertEquals(0, new GoodsCost(Goods.ORE, 10).available(v));
		assertFalse(new GoodsCost(Goods.ORE, 10).canPay(v));
	}

	@Test
	void salvagedLogsGoBackAsWood() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		v.stockpile.add(Goods.fromItem("minecraft:spruce_log"), 1);
		v.stockpile.add(Goods.fromItem("minecraft:cobblestone"), 1);
		assertEquals(1, v.stockpile.count(Goods.WOOD));
		assertEquals(1, v.stockpile.count("minecraft:cobblestone"));
	}

	@Test
	void payAllTakesNothingWhenOneCostIsMissing() {
		Village v = village();
		List<Cost> costs = List.of(new CoinsCost(30), new GoodsCost(Goods.METAL, 20));
		assertFalse(Cost.payAll(costs, v));
		assertEquals(100, v.treasury.balance());
		assertEquals(100, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void payAllTakesEveryCostWhenAllArePresent() {
		Village v = village();
		v.stockpile.add(Goods.METAL, 20);
		assertTrue(Cost.payAll(List.of(new CoinsCost(30), new GoodsCost(Goods.METAL, 20)), v));
		assertEquals(70, v.treasury.balance());
		assertEquals(0, v.stockpile.count(Goods.METAL));
	}
}
