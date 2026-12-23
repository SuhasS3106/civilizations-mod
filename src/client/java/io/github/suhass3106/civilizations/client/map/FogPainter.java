package io.github.suhass3106.civilizations.client.map;

import java.util.Random;
import net.minecraft.util.ARGB;

final class FogPainter {
	record Palette(int deep, int light) {
	}

	private static final int NOISE_SIZE = 256;
	private static final int NOISE_MASK = NOISE_SIZE - 1;
	private static final int COARSEST_CELL = 64;
	private static final int FINEST_CELL = 8;
	private static final long NOISE_SEED = 7919L;
	private static final double SLOW_DRIFT = 3.5;
	private static final double FAST_DRIFT = 7.0;
	private static final double FAST_LAYER_SCALE = 1.7;
	private static final double SLOW_WEIGHT = 0.62;
	private static final double CLEAR_BELOW = 0.06;
	private static final double HIDDEN_ABOVE = 0.94;
	private static final double WISP = 1.6;
	private static final float[] NOISE = noise();

	private FogPainter() {
	}

	static void paint(int[] pixels, int width, int height, MapProjection view, FogVeil veil, double seconds,
			Palette palette) {
		double scale = view.pixelScale();
		double driftX = MapCameraState.rotateX(view.rotation(), view.camX(), view.camZ()) * scale;
		double driftY = MapCameraState.rotateZ(view.rotation(), view.camX(), view.camZ()) * scale;
		for (int y = 0; y < height; y++) {
			double screenY = y + 0.5 - height * 0.5;
			for (int x = 0; x < width; x++) {
				double screenX = x + 0.5 - width * 0.5;
				double thickness = veil.at(
					view.camX() + MapCameraState.unrotateX(view.rotation(), screenX, screenY) / scale,
					view.camZ() + MapCameraState.unrotateZ(view.rotation(), screenX, screenY) / scale);
				pixels[y * width + x] = thickness <= 0.0 ? 0
					: colour(thickness, cloud(screenX + driftX, screenY + driftY, seconds), palette);
			}
		}
	}

	private static double cloud(double x, double y, double seconds) {
		double slow = sample(x + seconds * SLOW_DRIFT, y + seconds * SLOW_DRIFT * 0.4);
		double fast = sample(x * FAST_LAYER_SCALE - seconds * FAST_DRIFT, y * FAST_LAYER_SCALE + seconds * FAST_DRIFT * 0.6);
		return slow * SLOW_WEIGHT + fast * (1 - SLOW_WEIGHT);
	}

	private static int colour(double thickness, double cloud, Palette palette) {
		double fade = Math.clamp((thickness - CLEAR_BELOW) / (HIDDEN_ABOVE - CLEAR_BELOW), 0.0, 1.0);
		double cover = smooth(fade + (cloud - 0.5) * WISP * fade * (1 - fade));
		double shade = smooth((cloud - 0.25) / 0.5);
		return ARGB.color((int) Math.round(cover * 255), ARGB.srgbLerp((float) shade, palette.deep(), palette.light()));
	}

	private static double smooth(double value) {
		double t = Math.clamp(value, 0.0, 1.0);
		return t * t * (3 - 2 * t);
	}

	private static double sample(double x, double y) {
		long left = (long) Math.floor(x);
		long top = (long) Math.floor(y);
		double partX = x - left;
		double partY = y - top;
		double upper = noiseAt(left, top) * (1 - partX) + noiseAt(left + 1, top) * partX;
		double lower = noiseAt(left, top + 1) * (1 - partX) + noiseAt(left + 1, top + 1) * partX;
		return upper * (1 - partY) + lower * partY;
	}

	private static float noiseAt(long x, long y) {
		return NOISE[(int) (y & NOISE_MASK) * NOISE_SIZE + (int) (x & NOISE_MASK)];
	}

	private static float[] noise() {
		float[] values = new float[NOISE_SIZE * NOISE_SIZE];
		Random random = new Random(NOISE_SEED);
		float weight = 1f;
		for (int cell = COARSEST_CELL; cell >= FINEST_CELL; cell /= 2) {
			addOctave(values, cell, weight, random);
			weight *= 0.5f;
		}
		float min = Float.MAX_VALUE;
		float max = -Float.MAX_VALUE;
		for (float value : values) {
			min = Math.min(min, value);
			max = Math.max(max, value);
		}
		for (int i = 0; i < values.length; i++) {
			values[i] = (values[i] - min) / (max - min);
		}
		return values;
	}

	private static void addOctave(float[] values, int cell, float weight, Random random) {
		int points = NOISE_SIZE / cell;
		float[] lattice = new float[points * points];
		for (int i = 0; i < lattice.length; i++) {
			lattice[i] = random.nextFloat();
		}
		for (int y = 0; y < NOISE_SIZE; y++) {
			int row = y / cell;
			double partY = smooth((y % cell) / (double) cell);
			for (int x = 0; x < NOISE_SIZE; x++) {
				int column = x / cell;
				double partX = smooth((x % cell) / (double) cell);
				int nextColumn = (column + 1) % points;
				int nextRow = (row + 1) % points;
				double upper = lattice[row * points + column] * (1 - partX) + lattice[row * points + nextColumn] * partX;
				double lower = lattice[nextRow * points + column] * (1 - partX)
					+ lattice[nextRow * points + nextColumn] * partX;
				values[y * NOISE_SIZE + x] += (float) (weight * (upper * (1 - partY) + lower * partY));
			}
		}
	}
}
