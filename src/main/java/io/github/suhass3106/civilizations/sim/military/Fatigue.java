package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.Time;

public final class Fatigue {
	public static final int SLOW_HEALING = 1;
	public static final int SLOW = 2;
	public static final int WEAK = 3;
	public static final int HURT = 4;
	public static final double HEALING = 0.5;
	public static final float LOWEST_HEALTH = 6;
	private static final int FIRST_DAY = 3;

	private Fatigue() {
	}

	public static int stage(long ticksAwake) {
		return (int) Math.clamp(Time.day(ticksAwake) - FIRST_DAY + 1, 0, HURT);
	}

	public static float damage(int stage, float health) {
		return stage < HURT ? 0 : Math.clamp(health - LOWEST_HEALTH, 0, 1);
	}
}
