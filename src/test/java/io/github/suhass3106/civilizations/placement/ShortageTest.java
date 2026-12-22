package io.github.suhass3106.civilizations.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShortageTest {
	private static final List<Cost> STATION = List.of(new CoinsCost(3200), new GoodsCost(Goods.WOOD, 400),
		new GoodsCost(Goods.METAL, 150));

	private static Village village(long coins, long wood) {
		Village village = new Village(1, "Ryeford", new Pos(0, 64, 0), 3L);
		village.treasury.deposit(coins);
		village.stockpile.setCapacity(1000);
		village.stockpile.add(Goods.WOOD, wood);
		return village;
	}

	@Test
	void onlyTheGoodsThatAreShortAreListedWithTheMissingAmount() {
		String problem = Shortage.problem(STATION, village(10700, 100));

		assertEquals(List.of(new Shortage(Goods.WOOD, 300), new Shortage(Goods.METAL, 150)), Shortage.parse(problem));
	}

	@Test
	void aPlainProblemNameHasNoShortages() {
		assertEquals(List.of(), Shortage.parse("CANNOT_AFFORD"));
	}
}
