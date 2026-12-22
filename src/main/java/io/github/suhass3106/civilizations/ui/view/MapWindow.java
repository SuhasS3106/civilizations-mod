package io.github.suhass3106.civilizations.ui.view;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record MapWindow(int minChunkX, int minChunkZ) {
	public static final int CHUNKS = 144;
	public static final int MAX_CHUNK = 1_870_000;

	private static final int SNAP = 8;
	private static final int CHUNK = 16;

	public static MapWindow around(int chunkX, int chunkZ) {
		return new MapWindow(snap(chunkX) - CHUNKS / 2, snap(chunkZ) - CHUNKS / 2);
	}

	private static int snap(int chunk) {
		int inside = Math.clamp(chunk, -MAX_CHUNK, MAX_CHUNK);
		return Math.floorDiv(inside + SNAP / 2, SNAP) * SNAP;
	}

	public int minX() {
		return minChunkX * CHUNK;
	}

	public int minZ() {
		return minChunkZ * CHUNK;
	}

	public int blocks() {
		return CHUNKS * CHUNK;
	}

	public boolean touches(int x, int z, int reach) {
		return x >= minX() - reach && x < minX() + blocks() + reach
			&& z >= minZ() - reach && z < minZ() + blocks() + reach;
	}

	public List<TileKey> tilesFromTheMiddle() {
		List<TileKey> tiles = new ArrayList<>();
		for (int x = ForecastTile.tileAt(minX()); x <= ForecastTile.tileAt(minX() + blocks() - 1); x++) {
			for (int z = ForecastTile.tileAt(minZ()); z <= ForecastTile.tileAt(minZ() + blocks() - 1); z++) {
				tiles.add(new TileKey(x, z));
			}
		}
		double middleX = minX() + blocks() / 2.0;
		double middleZ = minZ() + blocks() / 2.0;
		tiles.sort(Comparator.comparingDouble(tile -> Math.hypot(tile.middleX() - middleX, tile.middleZ() - middleZ)));
		return tiles;
	}

	public record TileKey(int x, int z) {
		double middleX() {
			return (x + 0.5) * ForecastTile.BLOCKS;
		}

		double middleZ() {
			return (z + 0.5) * ForecastTile.BLOCKS;
		}

		public int distance(TileKey other) {
			return Math.max(Math.abs(x - other.x), Math.abs(z - other.z));
		}
	}
}
