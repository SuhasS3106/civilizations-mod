package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GoodsTest {
	@Test
	void logsBecomeWood() {
		assertEquals(Goods.WOOD, Goods.fromItem("minecraft:oak_log"));
		assertEquals(Goods.WOOD, Goods.fromItem("minecraft:stripped_birch_wood"));
		assertEquals(Goods.WOOD, Goods.fromItem("minecraft:crimson_stem"));
		assertEquals(Goods.WOOD, Goods.fromItem("minecraft:warped_hyphae"));
	}

	@Test
	void stoneStaysStone() {
		assertEquals("minecraft:stone", Goods.fromItem("minecraft:stone"));
		assertEquals("minecraft:cobblestone", Goods.fromItem("minecraft:cobblestone"));
	}

	@Test
	void coinsAreAGoodOfTheirOwn() {
		assertEquals("civilizations:coins", Goods.COINS);
	}
}
