package io.github.suhass3106.civilizations.sim.military.craft;

public final class DroneLink {
	public static final double FULL_RANGE = 200.0;
	public static final double MAX_RANGE = 300.0;
	public static final double WEAK_THRESHOLD = 0.25;
	public static final int FULL = 4800;
	public static final int CHARGE_PER_TICK = 2;
	public static final int LOW_THRESHOLD = FULL / 5;

	private DroneLink() {
	}

	public static double signal(double distance) {
		if (distance <= FULL_RANGE) {
			return 1.0;
		}
		if (distance >= MAX_RANGE) {
			return 0.0;
		}
		return (MAX_RANGE - distance) / (MAX_RANGE - FULL_RANGE);
	}

	public static boolean isWeak(double signal) {
		return signal < WEAK_THRESHOLD;
	}

	public static boolean isLost(double signal) {
		return signal <= 0.0;
	}

	public static int charge(int before, boolean flies, boolean atItsStart) {
		int clamped = Math.clamp(before, 0, FULL);
		if (flies) {
			return Math.max(0, clamped - 1);
		}
		if (atItsStart) {
			return Math.min(FULL, clamped + CHARGE_PER_TICK);
		}
		return clamped;
	}

	public static boolean isLow(int charge) {
		return charge <= LOW_THRESHOLD;
	}
}
