package io.github.suhass3106.civilizations.client.map;

import io.github.suhass3106.civilizations.ui.view.ViewPart.SightPart;

final class FogVeil {
	private static final float LIFT_SECONDS = 0.9f;
	private static final int BLUR_PASSES = 2;

	private SightPart sight = new SightPart(0, 0, 0, new byte[0]);
	private float[] thickness = new float[0];
	private float[] soft = new float[0];
	private boolean softened;
	private boolean settled;

	void follow(SightPart next) {
		if (next.equals(sight)) {
			return;
		}
		float[] moved = new float[next.size() * next.size()];
		for (int row = 0; row < next.size(); row++) {
			for (int column = 0; column < next.size(); column++) {
				moved[row * next.size() + column] = thicknessAt(
					next.minChunkX() + column - sight.minChunkX(), next.minChunkZ() + row - sight.minChunkZ());
			}
		}
		sight = next;
		thickness = moved;
		softened = false;
		settled = false;
	}

	boolean lift(float seconds) {
		if (settled) {
			return false;
		}
		float step = seconds / LIFT_SECONDS;
		settled = true;
		for (int row = 0; row < sight.size(); row++) {
			for (int column = 0; column < sight.size(); column++) {
				int index = row * sight.size() + column;
				float wanted = sight.sees(sight.minChunkX() + column, sight.minChunkZ() + row) ? 0f : 1f;
				float away = wanted - thickness[index];
				thickness[index] += Math.clamp(away, -step, step);
				settled &= thickness[index] == wanted;
			}
		}
		softened = false;
		return true;
	}

	void soften() {
		if (softened) {
			return;
		}
		softened = true;
		soft = thickness;
		for (int pass = 0; pass < BLUR_PASSES; pass++) {
			soft = blurred(blurred(soft, 1, 0), 0, 1);
		}
	}

	private float[] blurred(float[] source, int stepX, int stepZ) {
		int radius = SightPart.FADE_CHUNKS / BLUR_PASSES;
		int size = sight.size();
		float[] result = new float[source.length];
		for (int row = 0; row < size; row++) {
			for (int column = 0; column < size; column++) {
				float sum = 0f;
				for (int i = -radius; i <= radius; i++) {
					sum += cell(source, column + i * stepX, row + i * stepZ);
				}
				result[row * size + column] = sum / (2 * radius + 1);
			}
		}
		return result;
	}

	double at(double blockX, double blockZ) {
		double column = blockX / 16.0 - 0.5 - sight.minChunkX();
		double row = blockZ / 16.0 - 0.5 - sight.minChunkZ();
		int left = (int) Math.floor(column);
		int top = (int) Math.floor(row);
		double partX = column - left;
		double partZ = row - top;
		double upper = cell(soft, left, top) * (1 - partX) + cell(soft, left + 1, top) * partX;
		double lower = cell(soft, left, top + 1) * (1 - partX) + cell(soft, left + 1, top + 1) * partX;
		return upper * (1 - partZ) + lower * partZ;
	}

	private float thicknessAt(int column, int row) {
		return cell(thickness, column, row);
	}

	private float cell(float[] values, int column, int row) {
		int size = sight.size();
		return column < 0 || column >= size || row < 0 || row >= size ? 1f : values[row * size + column];
	}
}
