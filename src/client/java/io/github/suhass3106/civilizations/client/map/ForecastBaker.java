package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ForecastBaker {
	public enum Detail {
		NEAR(1),
		FAR(ForecastTile.BLOCKS_PER_CELL);

		private final int blocksPerCell;

		Detail(int blocksPerCell) {
			this.blocksPerCell = blocksPerCell;
		}

		int cells() {
			return ForecastTile.BLOCKS / blocksPerCell;
		}
	}

	record Paint(List<ViewPart.Rect> streets, List<ViewPart.Rect> roofs, List<ViewPart.Rect> fields) {
		static Paint of(ForecastTile tile, List<ViewPart.SettlementShape> settlements, Detail detail) {
			List<ViewPart.Rect> streets = new ArrayList<>();
			List<ViewPart.Rect> roofs = new ArrayList<>();
			List<ViewPart.Rect> fields = new ArrayList<>();
			for (ViewPart.SettlementShape settlement : settlements) {
				settlement.streets().stream().filter(street -> touches(tile, street)).forEach(streets::add);
				if (detail == Detail.FAR) {
					for (ViewPart.Outline building : settlement.buildings()) {
						ViewPart.Rect rect = new ViewPart.Rect(building.minX(), building.minZ(), building.maxX(),
							building.maxZ());
						if (touches(tile, rect)) {
							(building.definitionId().contains("field") ? fields : roofs).add(rect);
						}
					}
				}
			}
			return new Paint(streets, roofs, fields);
		}

		private static boolean touches(ForecastTile tile, ViewPart.Rect rect) {
			return rect.maxX() >= tile.minX() && rect.minX() < tile.minX() + ForecastTile.BLOCKS
				&& rect.maxZ() >= tile.minZ() && rect.minZ() < tile.minZ() + ForecastTile.BLOCKS;
		}
	}

	record Baked(int size, int[] pixels, Optional<int[]> canopy) {
	}

	private static final double EDGE_WAVE_BLOCKS = 5.0;
	private static final double EDGE_WAVE_HEIGHT = 6.0;
	private static final double SECOND_WAVE_OFFSET = 311.7;
	static final int TREE_GRID = 6;

	private ForecastBaker() {
	}

	static Baked bake(ForecastTile tile, Paint paint, Detail detail, int rotation, CanopyBaker.Stamps stamps) {
		ViewPart.MapPart part = part(tile, paint, detail);
		List<MapTerrainBaker.TreeAnchor> trees = detail == Detail.NEAR ? trees(part) : List.of();
		return new Baked(part.size() * MapTerrainBaker.TEX_SCALE, MapTerrainBaker.bakePixels(part, rotation),
			trees.isEmpty() ? Optional.empty() : Optional.of(CanopyBaker.bake(tile.key(), trees, stamps, rotation)));
	}

	static ViewPart.MapPart part(ForecastTile tile, Paint paint, Detail detail) {
		int size = detail.cells();
		byte[] cells = detail == Detail.FAR ? tile.cells().clone() : upsampled(tile);
		fill(cells, size, tile, detail, paint.streets(), MapTerrain.Kind.PATH_STONE);
		fill(cells, size, tile, detail, paint.fields(), MapTerrain.Kind.CROPS);
		fill(cells, size, tile, detail, paint.roofs(), MapTerrain.Kind.ROOF);
		return new ViewPart.MapPart(0, tile.key().x() * size, tile.key().z() * size, size, cells);
	}

	private static byte[] upsampled(ForecastTile tile) {
		byte[] blocks = new byte[ForecastTile.BLOCKS * ForecastTile.BLOCKS];
		for (int z = 0; z < ForecastTile.BLOCKS; z++) {
			for (int x = 0; x < ForecastTile.BLOCKS; x++) {
				double waveX = (tile.minX() + x) / EDGE_WAVE_BLOCKS;
				double waveZ = (tile.minZ() + z) / EDGE_WAVE_BLOCKS;
				blocks[z * ForecastTile.BLOCKS + x] = tile.cell(cellNear(x, waveX, waveZ),
					cellNear(z, waveX + SECOND_WAVE_OFFSET, waveZ));
			}
		}
		return blocks;
	}

	private static int cellNear(int block, double waveX, double waveZ) {
		double moved = block + (MapTerrainBaker.valueNoise(waveX, waveZ) - 0.5) * EDGE_WAVE_HEIGHT;
		return Math.clamp((int) Math.floor(moved / ForecastTile.BLOCKS_PER_CELL), 0, ForecastTile.CELLS - 1);
	}

	private static void fill(byte[] cells, int size, ForecastTile tile, Detail detail, List<ViewPart.Rect> rects,
			MapTerrain.Kind kind) {
		byte packed = MapTerrain.pack(kind, MapTerrain.SHADE_FLAT, 0);
		for (ViewPart.Rect rect : rects) {
			int minX = Math.max(0, firstCell(rect.minX() - tile.minX(), detail));
			int minZ = Math.max(0, firstCell(rect.minZ() - tile.minZ(), detail));
			int maxX = Math.min(size - 1, Math.max(minX, lastCell(rect.maxX() - tile.minX(), detail)));
			int maxZ = Math.min(size - 1, Math.max(minZ, lastCell(rect.maxZ() - tile.minZ(), detail)));
			for (int z = minZ; z <= maxZ; z++) {
				for (int x = minX; x <= maxX; x++) {
					cells[z * size + x] = packed;
				}
			}
		}
	}

	private static int firstCell(int block, Detail detail) {
		return Math.floorDiv(block + detail.blocksPerCell / 2, detail.blocksPerCell);
	}

	private static int lastCell(int block, Detail detail) {
		return Math.floorDiv(block + 1 + detail.blocksPerCell / 2, detail.blocksPerCell) - 1;
	}

	static List<MapTerrainBaker.TreeAnchor> trees(ViewPart.MapPart part) {
		List<MapTerrainBaker.TreeAnchor> trees = new ArrayList<>();
		for (int row = -Math.floorMod(part.minZ(), TREE_GRID); row < part.size(); row += TREE_GRID) {
			for (int column = -Math.floorMod(part.minX(), TREE_GRID); column < part.size(); column += TREE_GRID) {
				int roll = MapTerrainBaker.hash(part.minX() + column, part.minZ() + row);
				int x = column + Math.floorMod(roll, TREE_GRID);
				int z = row + Math.floorMod(roll >> 8, TREE_GRID);
				if (x < 0 || z < 0 || x >= part.size() || z >= part.size()) {
					continue;
				}
				byte packed = part.colours()[z * part.size() + x];
				if (MapTerrain.kind(packed) == MapTerrain.Kind.TREE_CANOPY) {
					trees.add(new MapTerrainBaker.TreeAnchor(part.minX() + x, part.minZ() + z,
						MapTerrain.variant(packed) == MapTerrain.VARIANT_PINE));
				}
			}
		}
		return List.copyOf(trees);
	}
}
