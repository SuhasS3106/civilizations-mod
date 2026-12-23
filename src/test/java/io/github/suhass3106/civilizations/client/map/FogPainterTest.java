package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.ui.view.ViewPart.SightPart;
import java.util.Arrays;
import java.util.BitSet;
import org.junit.jupiter.api.Test;

class FogPainterTest {
	private static final int SIDE = 160;
	private static final int CHUNKS = 144;
	private static final int SEEN_RADIUS = 12;
	private static final FogPainter.Palette PALETTE = new FogPainter.Palette(0xFF3B3F49, 0xFFB4B6B8);

	private static SightPart sight(int minChunk) {
		BitSet seen = new BitSet();
		for (int z = 0; z < CHUNKS; z++) {
			for (int x = 0; x < CHUNKS; x++) {
				if (Math.hypot(x + minChunk, z + minChunk) <= SEEN_RADIUS) {
					seen.set(z * CHUNKS + x);
				}
			}
		}
		return SightPart.of(minChunk, minChunk, CHUNKS, seen);
	}

	private static int[] paint(FogVeil veil, int rotation, double camX, double seconds) {
		int[] pixels = new int[SIDE * SIDE];
		veil.soften();
		FogPainter.paint(pixels, SIDE, SIDE, new MapProjection(rotation, camX, 0, 0, 0, SIDE / 1024f), veil, seconds,
			PALETTE);
		return pixels;
	}

	private static FogVeil lifted() {
		FogVeil veil = new FogVeil();
		veil.follow(sight(-72));
		int steps = 0;
		while (veil.lift(0.1f)) {
			assertTrue(++steps < 20);
		}
		return veil;
	}

	private static int alpha(int[] pixels, int x, int y) {
		return pixels[y * SIDE + x] >>> 24;
	}

	@Test
	void exploredLandIsClearAndUnknownLandIsHidden() {
		int[] pixels = paint(lifted(), 0, 0, 3);
		assertEquals(0, alpha(pixels, SIDE / 2, SIDE / 2));
		assertEquals(255, alpha(pixels, 2, 2));
		assertEquals(255, alpha(pixels, SIDE - 3, SIDE / 2));
	}

	@Test
	void theFogFadesSlowlyAtTheEdge() {
		int[] pixels = paint(lifted(), 0, 0, 3);
		int partlyClear = 0;
		for (int x = SIDE / 2; x < SIDE - 1; x++) {
			int here = alpha(pixels, x, SIDE / 2);
			int step = Math.abs(alpha(pixels, x + 1, SIDE / 2) - here);
			assertTrue(step < 50, "step " + step + " at " + x);
			partlyClear += here > 0 && here < 255 ? 1 : 0;
		}
		int pixelsPerChunk = SIDE * 16 / 1024;
		assertTrue(partlyClear >= 6 * pixelsPerChunk, "partly clear pixels: " + partlyClear);
	}

	@Test
	void theClearLandFollowsTheRotation() {
		FogVeil veil = lifted();
		int eastOfCamera = SIDE / 2 + 50;
		int westOfCamera = SIDE / 2 - 50;
		assertEquals(0, alpha(paint(veil, 0, -320, 0), eastOfCamera, SIDE / 2));
		assertEquals(0, alpha(paint(veil, 1, -320, 0), SIDE / 2, eastOfCamera));
		assertEquals(0, alpha(paint(veil, 2, -320, 0), westOfCamera, SIDE / 2));
		assertEquals(0, alpha(paint(veil, 3, -320, 0), SIDE / 2, westOfCamera));
	}

	@Test
	void theFogDrifts() {
		FogVeil veil = lifted();
		assertFalse(Arrays.equals(paint(veil, 0, 0, 0), paint(veil, 0, 0, 1)));
	}

	@Test
	void theFogLiftsSlowlyAndStaysLiftedWhenTheWindowMoves() {
		FogVeil veil = new FogVeil();
		veil.follow(sight(-72));
		veil.lift(0.1f);
		veil.soften();
		assertTrue(veil.at(0, 0) > 0.5 && veil.at(0, 0) < 1);
		FogVeil open = lifted();
		open.follow(sight(-64));
		open.soften();
		assertEquals(0, open.at(0, 0));
		assertEquals(1, open.at(700, 700));
	}
}
