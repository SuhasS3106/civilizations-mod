package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.List;
import org.junit.jupiter.api.Test;

class MapWindowTest {
	@Test
	void aWindowCoversTheLargestScaleAroundAnyFocus() {
		for (int chunk = -300; chunk <= 300; chunk++) {
			MapWindow window = MapWindow.around(chunk, -chunk);
			assertTrue(window.minChunkX() <= chunk - 64 && window.minChunkX() + MapWindow.CHUNKS >= chunk + 64);
			assertTrue(window.minChunkZ() <= -chunk - 64 && window.minChunkZ() + MapWindow.CHUNKS >= -chunk + 64);
		}
	}

	@Test
	void smallMovesStayInOneWindow() {
		assertEquals(MapWindow.around(0, 0), MapWindow.around(3, -3));
		assertNotEquals(MapWindow.around(0, 0), MapWindow.around(8, 0));
	}

	@Test
	void aFocusOutsideTheWorldIsMovedInside() {
		assertEquals(MapWindow.around(MapWindow.MAX_CHUNK, -MapWindow.MAX_CHUNK),
			MapWindow.around(Integer.MAX_VALUE, Integer.MIN_VALUE));
	}

	@Test
	void tilesStartInTheMiddleAndCoverTheWindow() {
		MapWindow window = MapWindow.around(100, 100);
		List<TileKey> tiles = window.tilesFromTheMiddle();
		assertTrue(tiles.getFirst().distance(new TileKey(100 / 16, 100 / 16)) <= 1);
		assertTrue(tiles.contains(new TileKey(ForecastTile.tileAt(window.minX()), ForecastTile.tileAt(window.minZ()))));
		assertTrue(tiles.contains(new TileKey(ForecastTile.tileAt(window.minX() + window.blocks() - 1),
			ForecastTile.tileAt(window.minZ() + window.blocks() - 1))));
	}
}
