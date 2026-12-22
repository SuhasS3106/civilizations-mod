package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MapTerrainBakerTest {
	private static final int SPACING_SQ = MapTerrainBaker.TREE_MIN_SPACING * MapTerrainBaker.TREE_MIN_SPACING;

	@Test
	void bakingIsDeterministicAndScaled() {
		byte[] tiles = new byte[9];
		Arrays.fill(tiles, MapTerrain.pack(MapTerrain.Kind.GRASS, MapTerrain.SHADE_FLAT, 0));
		tiles[4] = MapTerrain.pack(MapTerrain.Kind.WATER, MapTerrain.SHADE_FLAT, 0);
		ViewPart.MapPart part = new ViewPart.MapPart(1, 10, 20, 3, tiles);
		int[] first = MapTerrainBaker.bakePixels(part);
		int[] second = MapTerrainBaker.bakePixels(part);
		assertEquals(3 * MapTerrainBaker.TEX_SCALE * 3 * MapTerrainBaker.TEX_SCALE, first.length);
		assertArrayEquals(first, second);
	}

	@Test
	void waterAdjacentToLandDrawsShorelineBank() {
		byte[] tiles = new byte[9];
		Arrays.fill(tiles, MapTerrain.pack(MapTerrain.Kind.GRASS, MapTerrain.SHADE_FLAT, 0));
		tiles[4] = MapTerrain.pack(MapTerrain.Kind.WATER, MapTerrain.SHADE_FLAT, 0);
		ViewPart.MapPart part = new ViewPart.MapPart(1, 0, 0, 3, tiles);
		int[] pixels = MapTerrainBaker.bakePixels(part);
		int texSize = 3 * MapTerrainBaker.TEX_SCALE;
		int waterPixel = pixels[2 * texSize + 2];
		assertEquals(0xFF33362E, waterPixel);
	}

	@Test
	void treeExtractionRespectsMinimumSpacing() {
		int size = 12;
		byte[] tiles = new byte[size * size];
		Arrays.fill(tiles, MapTerrain.pack(MapTerrain.Kind.TREE_CANOPY, MapTerrain.SHADE_FLAT, MapTerrain.VARIANT_OAK));
		ViewPart.MapPart part = new ViewPart.MapPart(1, 0, 0, size, tiles);
		List<MapTerrainBaker.TreeAnchor> trees = MapTerrainBaker.extractTrees(part);
		assertTrue(trees.size() >= 4 && trees.size() <= 9);
		int minDistSq = MapTerrainBaker.TREE_MIN_SPACING * MapTerrainBaker.TREE_MIN_SPACING;
		for (int i = 0; i < trees.size(); i++) {
			for (int j = i + 1; j < trees.size(); j++) {
				int dx = trees.get(i).worldX() - trees.get(j).worldX();
				int dz = trees.get(i).worldZ() - trees.get(j).worldZ();
				assertTrue(dx * dx + dz * dz >= minDistSq);
			}
		}
	}

	@Test
	void eachCanopyCellIsNearATree() {
		int size = 60;
		byte[] tiles = new byte[size * size];
		Random random = new Random(3);
		byte canopy = MapTerrain.pack(MapTerrain.Kind.TREE_CANOPY, MapTerrain.SHADE_FLAT, MapTerrain.VARIANT_OAK);
		byte grass = MapTerrain.pack(MapTerrain.Kind.GRASS, MapTerrain.SHADE_FLAT, 0);
		for (int i = 0; i < tiles.length; i++) {
			tiles[i] = random.nextBoolean() ? canopy : grass;
		}
		List<MapTerrainBaker.TreeAnchor> trees =
			MapTerrainBaker.extractTrees(new ViewPart.MapPart(1, -100, 200, size, tiles));
		for (int i = 0; i < tiles.length; i++) {
			int x = -100 + i % size;
			int z = 200 + i / size;
			long near = trees.stream().filter(tree -> distanceSq(tree, x, z) < SPACING_SQ).count();
			assertTrue(tiles[i] != canopy || near > 0, "canopy at " + x + ", " + z);
		}
		for (MapTerrainBaker.TreeAnchor tree : trees) {
			assertEquals(1, trees.stream()
				.filter(other -> distanceSq(other, tree.worldX(), tree.worldZ()) < SPACING_SQ).count());
		}
	}

	private static int distanceSq(MapTerrainBaker.TreeAnchor tree, int x, int z) {
		int dx = tree.worldX() - x;
		int dz = tree.worldZ() - z;
		return dx * dx + dz * dz;
	}

	@Test
	void rotatedBakingMovesCellToRotatedQuadrant() {
		byte[] tiles = new byte[9];
		Arrays.fill(tiles, MapTerrain.pack(MapTerrain.Kind.GRASS, MapTerrain.SHADE_FLAT, 0));
		tiles[0] = MapTerrain.pack(MapTerrain.Kind.SNOW, MapTerrain.SHADE_FLAT, 0);
		ViewPart.MapPart part = new ViewPart.MapPart(1, 0, 0, 3, tiles);
		int texSize = 3 * MapTerrainBaker.TEX_SCALE;
		int[] rot0 = MapTerrainBaker.bakePixels(part, 0);
		int[] rot1 = MapTerrainBaker.bakePixels(part, 1);
		int[] rot2 = MapTerrainBaker.bakePixels(part, 2);
		int[] rot3 = MapTerrainBaker.bakePixels(part, 3);
		int topLeft = rot0[0];
		int topRight = rot1[(texSize - 1)];
		int bottomRight = rot2[(texSize - 1) * texSize + (texSize - 1)];
		int bottomLeft = rot3[(texSize - 1) * texSize];
		assertEquals(topLeft, topRight);
		assertEquals(topLeft, bottomRight);
		assertEquals(topLeft, bottomLeft);
	}
}
