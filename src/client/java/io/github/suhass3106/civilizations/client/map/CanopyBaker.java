package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.client.map.MapTerrainBaker.TreeAnchor;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
import java.util.Comparator;
import java.util.List;
import net.minecraft.util.ARGB;

final class CanopyBaker {
	static final int MARGIN = 12;
	static final int SIZE = (ForecastTile.BLOCKS + 2 * MARGIN) * MapTerrainBaker.TEX_SCALE;

	private static final int TREE_WIDTH = 15;
	private static final int TREE_HEIGHT = 18;
	private static final int SHADOW_WIDTH = 7;
	private static final int SHADOW_HEIGHT = 3;
	private static final int SHADOW = 0x58241A12;

	record Stamp(int width, int height, int[] pixels) {
		private Stamp scaled(int newWidth, int newHeight) {
			int[] scaled = new int[newWidth * newHeight];
			for (int y = 0; y < newHeight; y++) {
				for (int x = 0; x < newWidth; x++) {
					scaled[y * newWidth + x] = average(x * width / newWidth, y * height / newHeight,
						Math.ceilDiv((x + 1) * width, newWidth), Math.ceilDiv((y + 1) * height, newHeight));
				}
			}
			return new Stamp(newWidth, newHeight, scaled);
		}

		private int average(int minX, int minY, int maxX, int maxY) {
			int alpha = 0;
			int red = 0;
			int green = 0;
			int blue = 0;
			for (int y = minY; y < maxY; y++) {
				for (int x = minX; x < maxX; x++) {
					int pixel = pixels[y * width + x];
					int weight = ARGB.alpha(pixel);
					alpha += weight;
					red += ARGB.red(pixel) * weight;
					green += ARGB.green(pixel) * weight;
					blue += ARGB.blue(pixel) * weight;
				}
			}
			return alpha == 0 ? MapTerrainBaker.CLEAR
				: ARGB.color(alpha / ((maxX - minX) * (maxY - minY)), red / alpha, green / alpha, blue / alpha);
		}
	}

	record Stamps(Stamp oak, Stamp pine) {
		Stamps {
			oak = oak.scaled(TREE_WIDTH, TREE_HEIGHT);
			pine = pine.scaled(TREE_WIDTH, TREE_HEIGHT);
		}
	}

	private record Foot(int x, int y, boolean pine) {
	}

	private CanopyBaker() {
	}

	static int[] bake(TileKey key, List<TreeAnchor> trees, Stamps stamps, int rotation) {
		int[] pixels = new int[SIZE * SIZE];
		trees.stream().map(tree -> foot(key, tree, rotation))
			.sorted(Comparator.comparingInt(Foot::y).thenComparingInt(Foot::x))
			.forEach(foot -> {
				shade(pixels, foot);
				stamp(pixels, foot, foot.pine() ? stamps.pine() : stamps.oak());
			});
		return pixels;
	}

	private static Foot foot(TileKey key, TreeAnchor tree, int rotation) {
		double fromMiddleX = tree.worldX() + 0.5 - (key.x() + 0.5) * ForecastTile.BLOCKS;
		double fromMiddleZ = tree.worldZ() + 0.5 - (key.z() + 0.5) * ForecastTile.BLOCKS;
		return new Foot(pixel(MapCameraState.rotateX(rotation, fromMiddleX, fromMiddleZ)),
			pixel(MapCameraState.rotateZ(rotation, fromMiddleX, fromMiddleZ)), tree.pine());
	}

	private static int pixel(double blocksFromMiddle) {
		return (int) Math.floor(SIZE / 2.0 + blocksFromMiddle * MapTerrainBaker.TEX_SCALE);
	}

	private static void shade(int[] pixels, Foot foot) {
		for (int y = 0; y < SHADOW_HEIGHT; y++) {
			for (int x = 0; x < SHADOW_WIDTH; x++) {
				blend(pixels, foot.x() - SHADOW_WIDTH / 2 + x, foot.y() - 1 + y, SHADOW);
			}
		}
	}

	private static void stamp(int[] pixels, Foot foot, Stamp stamp) {
		for (int y = 0; y < stamp.height(); y++) {
			for (int x = 0; x < stamp.width(); x++) {
				blend(pixels, foot.x() - stamp.width() / 2 + x, foot.y() + 1 - stamp.height() + y,
					stamp.pixels()[y * stamp.width() + x]);
			}
		}
	}

	private static void blend(int[] pixels, int x, int y, int over) {
		int index = y * SIZE + x;
		int under = pixels[index];
		int overAlpha = ARGB.alpha(over);
		int underAlpha = ARGB.alpha(under) * (255 - overAlpha) / 255;
		int alpha = overAlpha + underAlpha;
		if (alpha > 0) {
			pixels[index] = ARGB.color(alpha,
				(ARGB.red(over) * overAlpha + ARGB.red(under) * underAlpha) / alpha,
				(ARGB.green(over) * overAlpha + ARGB.green(under) * underAlpha) / alpha,
				(ARGB.blue(over) * overAlpha + ARGB.blue(under) * underAlpha) / alpha);
		}
	}
}
