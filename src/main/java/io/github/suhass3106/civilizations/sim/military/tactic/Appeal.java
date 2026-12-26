package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public record Appeal(double aggressive, double trader, double defensive, double shooters, double stronger,
		double weaker, boolean waits) {
	public static final Appeal NONE = new Appeal(0, 0, 0, 0, 0, 0, false);
	private static final double EVEN = 0.5;

	public enum Reason {
		SHOOTERS,
		STRONGER,
		WEAKER,
		CHARACTER
	}

	public double score(Personality personality, KnownBattlefield known) {
		return parts(personality, known).values().stream().mapToDouble(part -> part).sum();
	}

	public Reason reason(Personality personality, KnownBattlefield known) {
		return Collections.max(parts(personality, known).entrySet(), Map.Entry.comparingByValue()).getKey();
	}

	private Map<Reason, Double> parts(Personality personality, KnownBattlefield known) {
		double advantage = (known.chance() - EVEN) / EVEN;
		Map<Reason, Double> parts = new EnumMap<>(Reason.class);
		parts.put(Reason.SHOOTERS, shooters * known.shooters());
		parts.put(Reason.STRONGER, stronger * Math.max(0, advantage));
		parts.put(Reason.WEAKER, weaker * Math.max(0, -advantage));
		parts.put(Reason.CHARACTER, switch (personality) {
			case AGGRESSIVE -> aggressive;
			case TRADER -> trader;
			case DEFENSIVE -> defensive;
		});
		return parts;
	}
}
