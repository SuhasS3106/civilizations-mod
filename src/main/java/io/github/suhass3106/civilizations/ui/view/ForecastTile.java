package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;

public record ForecastTile(TileKey key, byte[] cells) {
	public static final int BLOCKS = 256;
	public static final int BLOCKS_PER_CELL = 4;
	public static final int CELLS = BLOCKS / BLOCKS_PER_CELL;

	public ForecastTile {
		if (cells.length != CELLS * CELLS) {
			throw new IllegalArgumentException("a forecast tile has " + cells.length + " cells");
		}
	}

	public static int tileAt(int block) {
		return Math.floorDiv(block, BLOCKS);
	}

	public int minX() {
		return key.x() * BLOCKS;
	}

	public int minZ() {
		return key.z() * BLOCKS;
	}

	public byte cell(int column, int row) {
		return cells[row * CELLS + column];
	}
}
