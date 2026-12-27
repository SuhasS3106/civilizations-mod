package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.military.siege.WallPrices;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RepairPriceTest {
	private static final Path STRUCTURES = Path.of("src/main/resources/data/civilizations/structure");
	private static final List<Cost> HOUSE = List.of(new CoinsCost(40), new GoodsCost(Goods.WOOD, 40));

	@Test
	void priceIsTheShareOfTheConstructionPrice() {
		assertEquals(List.of(new CoinsCost(10), new GoodsCost(Goods.WOOD, 10)), RepairPrice.of(HOUSE, 0.25));
	}

	@Test
	void eachGoodIsRoundedUp() {
		assertEquals(List.of(new GoodsCost(Goods.WOOD, 2)), RepairPrice.of(List.of(new GoodsCost(Goods.WOOD, 15)), 0.1));
		assertEquals(List.of(new GoodsCost(Goods.WOOD, 7)), RepairPrice.of(List.of(new GoodsCost(Goods.WOOD, 100)), 0.07));
	}

	@Test
	void aFullLossCostsTheConstructionPrice() {
		assertEquals(HOUSE, RepairPrice.of(HOUSE, 1));
	}

	@Test
	void missingGoodsAreTheShortage() {
		ArmyScene scene = new ArmyScene();
		Village town = scene.capital(scene.kingdom("Arden", 4));
		town.treasury.deposit(100);
		town.stockpile.add(Goods.WOOD, 28);
		long wood = 40 - town.stockpile.count(Goods.WOOD);
		assertEquals(List.of(new GoodsCost(Goods.WOOD, wood)), RepairPrice.missing(HOUSE, town));
	}

	@Test
	void wallsHaveAPrice() throws IOException {
		for (String name : List.of("wall", "wall_corner", "wall_tower", "gate", "star_fort_wall", "star_fort_corner",
				"star_fort_gate")) {
			try (Stream<Path> levels = Files.list(STRUCTURES.resolve(name))) {
				List<String> ids = levels.map(file -> "civilizations:" + name + "/"
					+ file.getFileName().toString().replace(".nbt", "")).toList();
				assertFalse(ids.isEmpty(), name);
				ids.forEach(id -> assertTrue(WallPrices.of(id).stream().anyMatch(CoinsCost.class::isInstance), id));
			}
		}
	}
}
