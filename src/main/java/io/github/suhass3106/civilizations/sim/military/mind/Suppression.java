package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Experience;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.brain.Brains;

public record Suppression(double level, long tick) {
	public static final Suppression NONE = new Suppression(0, 0);
	public static final double FULL = 1;
	public static final double LOOKS_FOR_COVER = 0.5;
	public static final double NEAR = 2;
	private static final double ENDS_AFTER_TICKS = 100;
	private static final double OF_ONE_BULLET = 0.06;
	private static final double VETERAN_PART = 0.5;
	private static final double STOPPED = 0.9;
	private static final double SLOWEST = 0.5;
	private static final double WIDEST_SPREAD = 2.5;

	public static void near(Squad squad, int bullets, long tick) {
		near(squad, bullets, tick, Brains.level(squad));
	}

	public static void near(CivWorldState state, Squad squad, int bullets, long tick) {
		near(squad, bullets, tick, Brains.level(state, squad));
	}

	private static void near(Squad squad, int bullets, long tick, BrainLevel brain) {
		double experience = squad.members.stream().mapToDouble(soldier -> soldier.experience).average().orElse(0);
		double effect = bullets * OF_ONE_BULLET * (1 - VETERAN_PART * Experience.part(experience))
			* Brains.suppressionFactor(brain);
		squad.suppression = new Suppression(Math.min(FULL, of(squad, tick) + effect), tick);
	}

	public static double of(Squad squad, long tick) {
		double passed = Math.max(0, tick - squad.suppression.tick) / ENDS_AFTER_TICKS;
		return Math.max(0, squad.suppression.level - passed);
	}

	public static boolean stops(Squad squad, long tick) {
		return of(squad, tick) >= STOPPED;
	}

	public static double speed(Squad squad, long tick) {
		return 1 - (1 - SLOWEST) * of(squad, tick);
	}

	public static double spread(Squad squad, long tick) {
		return 1 + (WIDEST_SPREAD - 1) * of(squad, tick);
	}
}
