package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.MapTerrain.Kind;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.List;
import org.junit.jupiter.api.Test;

class TerrainForecastTest {
	private record Uniform(Land land, String biome, int y) implements WorldSampler {
		@Override
		public Land land(int x, int z) {
			return land;
		}

		@Override
		public String biome(int x, int z) {
			return biome;
		}

		@Override
		public int naturalY(int x, int z) {
			return y;
		}

		@Override
		public int roughY(int x, int z) {
			return y;
		}

		@Override
		public int seaLevel() {
			return 63;
		}
	}

	private static byte firstCell(Land land, String biome, int y) {
		return new TerrainForecast(new Uniform(land, biome, y)).tile(new TileKey(0, 0), List.of()).cell(0, 0);
	}

	private static Kind kind(Land land, String biome, int y) {
		return MapTerrain.kind(firstCell(land, biome, y));
	}

	@Test
	void biomeAndHeightGiveTheKind() {
		assertEquals(Kind.GRASS, kind(Land.FARMLAND, "minecraft:plains", 70));
		assertEquals(Kind.SAND, kind(Land.FARMLAND, "minecraft:desert", 70));
		assertEquals(Kind.SAND, kind(Land.FARMLAND, "minecraft:beach", 64));
		assertEquals(Kind.STONE, kind(Land.ROCKY, "minecraft:stony_shore", 70));
		assertEquals(Kind.SNOW, kind(Land.ROCKY, "minecraft:frozen_peaks", 160));
		assertEquals(Kind.TREE_CANOPY, kind(Land.FOREST, "minecraft:old_growth_pine_taiga", 70));
		assertEquals(Kind.WATER, kind(Land.RIVER, "minecraft:river", 70));
		assertEquals(Kind.WATER, kind(Land.FARMLAND, "minecraft:plains", 58));
		assertEquals(Kind.DEEP_WATER, kind(Land.FARMLAND, "minecraft:deep_ocean", 30));
	}

	@Test
	void taigaHasPines() {
		assertEquals(MapTerrain.VARIANT_PINE, MapTerrain.variant(firstCell(Land.FOREST, "minecraft:taiga", 70)));
	}

	@Test
	void settlementGroundIsDryAndOpen() {
		GroundPad pad = new GroundPad(0, 0, 32, 32, 64);
		ForecastTile tile = new TerrainForecast(new Uniform(Land.FOREST, "minecraft:forest", 50))
			.tile(new TileKey(0, 0), List.of(pad));
		assertEquals(Kind.GRASS, MapTerrain.kind(tile.cell(0, 0)));
		assertEquals(Kind.DEEP_WATER, MapTerrain.kind(tile.cell(20, 20)));
	}

	@Test
	void theSameSeedGivesTheSameTile() {
		TerrainForecast forecast = new TerrainForecast(new Uniform(Land.FOREST, "minecraft:forest", 70));
		assertArrayEquals(forecast.tile(new TileKey(-3, 9), List.of()).cells(),
			forecast.tile(new TileKey(-3, 9), List.of()).cells());
	}
}
