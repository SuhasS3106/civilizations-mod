package io.github.suhass3106.civilizations.sim.military.portal;

public record RoadSize(int width, int length, int height) {
	public RoadSize {
		if (width < 3 || width % 2 == 0 || length < 1 || height < 3) {
			throw new IllegalArgumentException("a road part cannot be " + width + " x " + height + " x " + length);
		}
	}

	int half() {
		return width / 2;
	}
}
