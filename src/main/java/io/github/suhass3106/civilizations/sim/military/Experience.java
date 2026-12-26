package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.brain.Brains;

public final class Experience {
	public static final double FULL = 100;
	public static final double WON_BATTLE = 10;
	public static final double LARGEST_EFFECT = 0.15;

	private Experience() {
	}

	public static double part(double experience) {
		return Math.clamp(experience / FULL, 0, 1);
	}

	public static double courage(Squad squad) {
		double mean = squad.members.stream().mapToDouble(soldier -> soldier.experience).average().orElse(0);
		return (1 - LARGEST_EFFECT * part(mean)) * Brains.fearFactor(Brains.level(squad));
	}

	public static double courage(CivWorldState state, Squad squad) {
		double mean = squad.members.stream().mapToDouble(soldier -> soldier.experience).average().orElse(0);
		return (1 - LARGEST_EFFECT * part(mean)) * Brains.fearFactor(Brains.level(state, squad));
	}

	public static void win(Squad squad) {
		squad.members.forEach(soldier -> soldier.experience = Math.min(FULL, soldier.experience + WON_BATTLE));
	}
}
