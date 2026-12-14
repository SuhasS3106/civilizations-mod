package io.github.suhass3106.civilizations.sim.rail;

public record BridgeSpan(double sStart, double sEnd, CardinalDir axis, int crossCoord, BridgeStyle style) {
	public static final int HALF_WIDTH = 3;

	public double length() {
		return sEnd - sStart;
	}

	public boolean contains(double s) {
		return sStart <= s && s < sEnd;
	}
}
