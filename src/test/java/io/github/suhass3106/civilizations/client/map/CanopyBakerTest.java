package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.client.map.CanopyBaker.Stamp;
import io.github.suhass3106.civilizations.client.map.CanopyBaker.Stamps;
import io.github.suhass3106.civilizations.client.map.MapTerrainBaker.TreeAnchor;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class CanopyBakerTest {
	private static final int OAK = 0xFF00FF00;
	private static final int PINE = 0xFF0000FF;
	private static final int LIFT_BLOCKS = 4;
	private static final TileKey KEY = new TileKey(-1, 0);
	private static final int MIN_X = -ForecastTile.BLOCKS;
	private static final Stamps STAMPS = new Stamps(solid(OAK), solid(PINE));

	private static Stamp solid(int colour) {
		int[] pixels = new int[24 * 28];
		Arrays.fill(pixels, colour);
		return new Stamp(24, 28, pixels);
	}

	private static int crownOf(int[] pixels, int rotation, TreeAnchor tree) {
		double half = ForecastTile.BLOCKS / 2.0;
		MapProjection projection = new MapProjection(rotation, MIN_X + half, half, CanopyBaker.SIZE / 2.0,
			CanopyBaker.SIZE / 2.0, MapTerrainBaker.TEX_SCALE);
		int x = (int) projection.screenX(tree.worldX() + 0.5, tree.worldZ() + 0.5);
		int y = (int) projection.screenY(tree.worldX() + 0.5, tree.worldZ() + 0.5);
		return pixels[(y - LIFT_BLOCKS * MapTerrainBaker.TEX_SCALE) * CanopyBaker.SIZE + x];
	}

	@Test
	void eachTreeStandsOnItsAnchorInEachRotation() {
		TreeAnchor oak = new TreeAnchor(MIN_X + 40, 90, false);
		TreeAnchor pine = new TreeAnchor(MIN_X + 200, 30, true);
		for (int rotation = 0; rotation < MapCameraState.ROTATIONS; rotation++) {
			int[] pixels = CanopyBaker.bake(KEY, List.of(oak, pine), STAMPS, rotation);
			assertEquals(OAK, crownOf(pixels, rotation, oak), "oak in rotation " + rotation);
			assertEquals(PINE, crownOf(pixels, rotation, pine), "pine in rotation " + rotation);
		}
	}

	@Test
	void aTreeInTheCornerIsNotCut() {
		int whole = drawn(new TreeAnchor(MIN_X + 100, 100, false));
		assertTrue(whole > 0);
		assertEquals(whole, drawn(new TreeAnchor(MIN_X, 0, false)));
		assertEquals(whole, drawn(new TreeAnchor(MIN_X + ForecastTile.BLOCKS - 1, ForecastTile.BLOCKS - 1, false)));
	}

	private static int drawn(TreeAnchor tree) {
		return (int) Arrays.stream(CanopyBaker.bake(KEY, List.of(tree), STAMPS, 0)).filter(pixel -> pixel == OAK)
			.count();
	}

	@Test
	void theNearestTreeIsInFront() {
		TreeAnchor behind = new TreeAnchor(MIN_X + 100, 100, false);
		TreeAnchor front = new TreeAnchor(MIN_X + 100, 103, true);
		assertEquals(PINE, crownOf(CanopyBaker.bake(KEY, List.of(front, behind), STAMPS, 0), 0, front));
		assertEquals(OAK, crownOf(CanopyBaker.bake(KEY, List.of(front, behind), STAMPS, 2), 2, behind));
	}
}
