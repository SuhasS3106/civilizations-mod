package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;

public enum Standing {
	FRIENDLY,
	NEUTRAL,
	WARNED,
	HOSTILE;

	public static Standing of(int reputation, KingdomSettings settings) {
		if (reputation >= settings.friendlyThreshold()) {
			return FRIENDLY;
		}
		if (reputation <= settings.hostileThreshold()) {
			return HOSTILE;
		}
		if (reputation <= settings.warnedThreshold()) {
			return WARNED;
		}
		return NEUTRAL;
	}
}
