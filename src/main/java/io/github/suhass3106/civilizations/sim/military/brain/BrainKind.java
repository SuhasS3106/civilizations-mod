package io.github.suhass3106.civilizations.sim.military.brain;

import java.util.Locale;

public enum BrainKind {
	CLOSE,
	SHOOTER;

	public static BrainKind of(boolean shoots) {
		return shoots ? SHOOTER : CLOSE;
	}

	public String file(BrainLevel level) {
		return name().toLowerCase(Locale.ROOT) + "_" + (level.ordinal() + 1);
	}
}
