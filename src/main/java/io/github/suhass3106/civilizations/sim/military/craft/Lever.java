package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.List;

public final class Lever {
	static final double THROTTLE_PER_TICK = 0.04;
	private static final List<Double> ENGINE_STEPS = List.of(-1.0, 0.0, 1 / 3.0, 2 / 3.0, 1.0);

	private Lever() {
	}

	public static double throttle(double now, boolean more, boolean less) {
		double change = (more ? THROTTLE_PER_TICK : 0) - (less ? THROTTLE_PER_TICK : 0);
		return Math.clamp(now + change, 0.0, 1.0);
	}

	public static double engineStep(double now, boolean morePressed, boolean lessPressed) {
		int change = (morePressed ? 1 : 0) - (lessPressed ? 1 : 0);
		int step = Math.clamp(nearestStep(now) + change, 0, ENGINE_STEPS.size() - 1);
		return ENGINE_STEPS.get(step);
	}

	public static int nearestStep(double power) {
		int nearest = 0;
		for (int i = 1; i < ENGINE_STEPS.size(); i++) {
			if (Math.abs(ENGINE_STEPS.get(i) - power) < Math.abs(ENGINE_STEPS.get(nearest) - power)) {
				nearest = i;
			}
		}
		return nearest;
	}
}
