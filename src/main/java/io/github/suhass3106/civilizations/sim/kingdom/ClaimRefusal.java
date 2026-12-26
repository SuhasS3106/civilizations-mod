package io.github.suhass3106.civilizations.sim.kingdom;

import java.util.Locale;

public enum ClaimRefusal {
	NO_KINGDOM,
	NOT_THERE,
	SURVEYING,
	NOT_RESOURCE_LAND,
	LAND_CLAIMED,
	HELD_BY_OTHER,
	OUTPOST_EXISTS,
	TOO_FAR,
	CANNOT_PAY,
	NOT_ENOUGH_BUILDERS,
	NO_FLAT_GROUND,
	WRONG_CAMP;

	public String textKey() {
		return "civilizations.claim.refused." + name().toLowerCase(Locale.ROOT);
	}
}
