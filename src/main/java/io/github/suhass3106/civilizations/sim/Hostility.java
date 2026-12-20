package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.reputation.Standing;

public final class Hostility {
	public enum Reaction {
		IGNORE,
		ATTACK,
		FLEE
	}

	private Hostility() {
	}

	public static Reaction reaction(Citizen citizen, boolean healthy, Standing standing, boolean exile) {
		if (citizen.job == Job.GUARD) {
			return standing == Standing.HOSTILE || exile ? Reaction.ATTACK : Reaction.IGNORE;
		}
		if (standing != Standing.HOSTILE) {
			return Reaction.IGNORE;
		}
		if (citizen.child || citizen.nitwit || !healthy) {
			return Reaction.FLEE;
		}
		return Reaction.ATTACK;
	}
}
