package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.Optional;

public enum GunSide {
	ALL_AROUND,
	LEFT,
	RIGHT;

	private static final double ACROSS = 90;
	private static final double HALF_ARC = 45;

	public static Optional<GunSide> of(double yawOfTheCraft, double yawToTheTarget) {
		double turn = Math.IEEEremainder(yawToTheTarget - yawOfTheCraft, 360);
		if (Math.abs(Math.abs(turn) - ACROSS) > HALF_ARC) {
			return Optional.empty();
		}
		return Optional.of(turn < 0 ? LEFT : RIGHT);
	}
}
