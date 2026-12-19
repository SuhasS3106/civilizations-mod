package io.github.suhass3106.civilizations.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlantPaletteTest {
	@ParameterizedTest
	@CsvSource({
		"minecraft:plains, minecraft:oak_log, minecraft:oak_leaves, minecraft:bush",
		"minecraft:savanna, minecraft:acacia_log, minecraft:acacia_leaves, minecraft:bush",
		"minecraft:savanna_plateau, minecraft:acacia_log, minecraft:acacia_leaves, minecraft:bush",
		"minecraft:taiga, minecraft:spruce_log, minecraft:spruce_leaves, minecraft:fern",
		"minecraft:snowy_plains, minecraft:spruce_log, minecraft:spruce_leaves, minecraft:fern",
		"minecraft:desert, minecraft:cactus, minecraft:air, minecraft:dead_bush",
		"other:unknown, minecraft:oak_log, minecraft:oak_leaves, minecraft:bush"})
	void plantsComeFromTheBiome(String biome, String log, String leaves, String bush) {
		PlantPalette palette = PlantPalette.of(biome);
		assertEquals(log, palette.log());
		assertEquals(leaves, palette.leaves());
		assertEquals(bush, palette.bush());
		assertFalse(palette.flowers().isEmpty());
	}

	@ParameterizedTest
	@CsvSource({
		"minecraft:desert, minecraft:smooth_sandstone, minecraft:sand",
		"minecraft:taiga, minecraft:dirt_path, minecraft:grass_block"})
	void groundComesFromTheBiome(String biome, String street, String soil) {
		assertEquals(street, PlantPalette.of(biome).street());
		assertEquals(soil, PlantPalette.of(biome).soil());
	}
}
