package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.MapTerrain.Kind;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.List;
import java.util.stream.Stream;

public final class TerrainForecast {
	private static final int MIDDLE_OF_CELL = ForecastTile.BLOCKS_PER_CELL / 2;
	private static final int SLOPE_CELLS = 4;
	private static final int STEEP = 10;
	private static final int GENTLE = 2;
	private static final int DEEP = 10;

	private final class Heights {
		private static final int SIDE = ForecastTile.CELLS + SLOPE_CELLS;

		private final int[] heights = new int[SIDE * SIDE];

		private Heights(TileKey key) {
			for (int row = 0; row < SIDE; row++) {
				for (int column = 0; column < SIDE; column++) {
					heights[row * SIDE + column] = sampler.roughY(blockAt(key.x(), column - SLOPE_CELLS),
						blockAt(key.z(), row - SLOPE_CELLS));
				}
			}
		}

		private int at(int column, int row) {
			return heights[(row + SLOPE_CELLS) * SIDE + column + SLOPE_CELLS];
		}

		private int shade(int column, int row) {
			int rise = 2 * at(column, row) - at(column - SLOPE_CELLS, row) - at(column, row - SLOPE_CELLS);
			if (rise <= -STEEP) {
				return MapTerrain.SHADE_DROP;
			}
			if (rise < -GENTLE) {
				return MapTerrain.SHADE_SLOPE;
			}
			return rise > GENTLE ? MapTerrain.SHADE_RAISED : MapTerrain.SHADE_FLAT;
		}
	}

	private final WorldSampler sampler;

	public TerrainForecast(WorldSampler sampler) {
		this.sampler = sampler;
	}

	public ForecastTile tile(TileKey key, List<GroundPad> pads) {
		Heights heights = new Heights(key);
		byte[] cells = new byte[ForecastTile.CELLS * ForecastTile.CELLS];
		for (int row = 0; row < ForecastTile.CELLS; row++) {
			for (int column = 0; column < ForecastTile.CELLS; column++) {
				cells[row * ForecastTile.CELLS + column] = cell(blockAt(key.x(), column), blockAt(key.z(), row), pads,
					heights.at(column, row), heights.shade(column, row));
			}
		}
		return new ForecastTile(key, cells);
	}

	private static int blockAt(int tile, int cell) {
		return tile * ForecastTile.BLOCKS + cell * ForecastTile.BLOCKS_PER_CELL + MIDDLE_OF_CELL;
	}

	private byte cell(int x, int z, List<GroundPad> pads, int y, int shade) {
		String biome = path(sampler.biome(x, z));
		boolean levelled = pads.stream().anyMatch(pad -> pad.distance(x, z) <= 0);
		Kind kind = levelled ? settled(biome) : natural(sampler.land(x, z), biome, y);
		boolean flat = levelled || kind == Kind.WATER || kind == Kind.DEEP_WATER;
		return MapTerrain.pack(kind, flat ? MapTerrain.SHADE_FLAT : shade, variant(kind, biome));
	}

	private static String path(String biome) {
		return biome.substring(biome.indexOf(':') + 1);
	}

	private static Kind settled(String biome) {
		return isCold(biome) ? Kind.SNOW : Kind.GRASS;
	}

	private Kind natural(Land land, String biome, int y) {
		int depth = sampler.seaLevel() - 1 - y;
		if (land == Land.RIVER || depth > 0) {
			if (isCold(biome)) {
				return Kind.SNOW;
			}
			return depth > DEEP ? Kind.DEEP_WATER : Kind.WATER;
		}
		if (isCold(biome)) {
			return Kind.SNOW;
		}
		if (has(biome, "desert", "badlands") || biome.equals("beach")) {
			return Kind.SAND;
		}
		if (land == Land.FOREST || land == Land.JUNGLE || has(biome, "forest", "taiga", "jungle", "pale_garden")) {
			return Kind.TREE_CANOPY;
		}
		if (land == Land.ROCKY || has(biome, "stony", "windswept", "peaks")) {
			return Kind.STONE;
		}
		if (has(biome, "meadow", "flower", "cherry")) {
			return Kind.MEADOW;
		}
		return has(biome, "swamp") ? Kind.FOREST_FLOOR : Kind.GRASS;
	}

	private static boolean isCold(String biome) {
		return biome.equals("grove") || has(biome, "snowy", "frozen", "ice_spikes", "jagged");
	}

	private static boolean has(String biome, String... words) {
		return Stream.of(words).anyMatch(biome::contains);
	}

	private static int variant(Kind kind, String biome) {
		if (kind != Kind.TREE_CANOPY) {
			return 0;
		}
		if (has(biome, "taiga")) {
			return MapTerrain.VARIANT_PINE;
		}
		if (has(biome, "birch", "pale")) {
			return MapTerrain.VARIANT_BIRCH;
		}
		return has(biome, "dark") ? MapTerrain.VARIANT_DARK : MapTerrain.VARIANT_OAK;
	}
}
