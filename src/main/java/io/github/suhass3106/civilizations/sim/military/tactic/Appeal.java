package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.kingdom.Personality;

public record Appeal(double aggressive, double trader, double defensive, double shooters, double stronger,
		double weaker, boolean waits) {
	public static final Appeal NONE = new Appeal(0, 0, 0, 0, 0, 0, false);
	private static final double EVEN = 0.5;

	public double score(Personality personality, KnownBattlefield known) {
		double taste = switch (personality) {
			case AGGRESSIVE -> aggressive;
			case TRADER -> trader;
			case DEFENSIVE -> defensive;
		};
		double advantage = (known.chance() - EVEN) / EVEN;
		return taste + shooters * known.shooters()
			+ stronger * Math.max(0, advantage) + weaker * Math.max(0, -advantage);
	}
}
