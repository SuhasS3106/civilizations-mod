package io.github.suhass3106.civilizations.client.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.client.map.ForecastBaker.Baked;
import io.github.suhass3106.civilizations.client.map.ForecastBaker.Detail;
import io.github.suhass3106.civilizations.client.map.ForecastBaker.Paint;
import io.github.suhass3106.civilizations.client.map.MapTerrainBaker.TreeAnchor;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.MapTerrain.Kind;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ForecastBakerTest {
	private static final CanopyBaker.Stamp STAMP = new CanopyBaker.Stamp(1, 1, new int[] {0xFF00FF00});
	private static final CanopyBaker.Stamps STAMPS = new CanopyBaker.Stamps(STAMP, STAMP);
	private static final ForecastTile FOREST = tile(new TileKey(-1, 0), Kind.TREE_CANOPY);
	private static final ViewPart.SettlementShape TOWN = new ViewPart.SettlementShape("Ashford", "Arden", 1, true,
		-100, 100, List.of(new ViewPart.Rect(-120, 98, -80, 102)),
		List.of(new ViewPart.Outline(0, "civilizations:house", -100, 110, -90, 120, false),
			new ViewPart.Outline(1, "civilizations:wheat_field", -80, 110, -70, 120, false)));

	private static ForecastTile tile(TileKey key, Kind kind) {
		byte[] cells = new byte[ForecastTile.CELLS * ForecastTile.CELLS];
		Arrays.fill(cells, MapTerrain.pack(kind, MapTerrain.SHADE_FLAT, 0));
		return new ForecastTile(key, cells);
	}

	private static Kind kindAt(ViewPart.MapPart part, Detail detail, int x, int z) {
		int perCell = ForecastTile.BLOCKS / detail.cells();
		return MapTerrain.kind(part.colours()[(z - FOREST.minZ()) / perCell * part.size() + (x - FOREST.minX()) / perCell]);
	}

	@Test
	void theFarMapPaintsStreetsRoofsAndFields() {
		ViewPart.MapPart part = ForecastBaker.part(FOREST, Paint.of(FOREST, List.of(TOWN), Detail.FAR), Detail.FAR);
		assertEquals(Kind.PATH_STONE, kindAt(part, Detail.FAR, -100, 100));
		assertEquals(Kind.ROOF, kindAt(part, Detail.FAR, -95, 115));
		assertEquals(Kind.CROPS, kindAt(part, Detail.FAR, -75, 115));
		assertEquals(Kind.TREE_CANOPY, kindAt(part, Detail.FAR, -20, 20));
	}

	@Test
	void theNearMapLeavesBuildingsToTheSprites() {
		ViewPart.MapPart part = ForecastBaker.part(FOREST, Paint.of(FOREST, List.of(TOWN), Detail.NEAR), Detail.NEAR);
		assertEquals(Kind.PATH_STONE, kindAt(part, Detail.NEAR, -120, 98));
		assertEquals(Kind.TREE_CANOPY, kindAt(part, Detail.NEAR, -121, 98));
		assertEquals(Kind.TREE_CANOPY, kindAt(part, Detail.NEAR, -95, 115));
	}

	@Test
	void onlyForestsGetTreesAndTreesStayInTheTile() {
		Paint bare = new Paint(List.of(), List.of(), List.of());
		List<TreeAnchor> trees = ForecastBaker.trees(ForecastBaker.part(FOREST, bare, Detail.NEAR));
		assertFalse(trees.isEmpty());
		assertTrue(trees.stream().allMatch(tree -> ForecastTile.tileAt(tree.worldX()) == -1
			&& ForecastTile.tileAt(tree.worldZ()) == 0));
		Baked forest = ForecastBaker.bake(FOREST, bare, Detail.NEAR, 0, STAMPS);
		assertEquals(forest.size() * forest.size(), forest.pixels().length);
		assertEquals(CanopyBaker.SIZE * CanopyBaker.SIZE, forest.canopy().orElseThrow().length);
		ForecastTile meadow = tile(new TileKey(0, 0), Kind.GRASS);
		assertTrue(ForecastBaker.bake(meadow, bare, Detail.NEAR, 0, STAMPS).canopy().isEmpty());
		assertTrue(ForecastBaker.bake(FOREST, bare, Detail.FAR, 0, STAMPS).canopy().isEmpty());
	}

	@Test
	void aForestHasNoGapWhereTwoTilesMeet() {
		Paint bare = new Paint(List.of(), List.of(), List.of());
		int spacing = ForecastBaker.TREE_GRID;
		for (int x = -4; x <= 4; x++) {
			ForecastTile tile = tile(new TileKey(x, 0), Kind.TREE_CANOPY);
			int east = tile.minX() + ForecastTile.BLOCKS;
			long atTheSeam = ForecastBaker.trees(ForecastBaker.part(tile, bare, Detail.NEAR)).stream()
				.filter(tree -> tree.worldX() >= east - spacing).count();
			assertTrue(atTheSeam >= ForecastTile.BLOCKS / spacing / 2, "trees at the east edge of tile " + x);
		}
	}

	@Test
	void aSettlementOutsideTheTilePaintsNothing() {
		ForecastTile far = tile(new TileKey(20, 20), Kind.GRASS);
		assertEquals(new Paint(List.of(), List.of(), List.of()), Paint.of(far, List.of(TOWN), Detail.FAR));
	}
}
