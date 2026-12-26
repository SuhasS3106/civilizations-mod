package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.Village;

public final class FullTowns {
	public static final int DAYS_UNTIL_THE_NEXT_TRY = 30;

	private FullTowns() {
	}

	public static void noPlace(Village town, String building, long day) {
		town.noPlaceSince.put(building, day);
	}

	public static boolean canTry(Village town, String building, long day) {
		Long since = town.noPlaceSince.get(building);
		return since == null || day - since >= DAYS_UNTIL_THE_NEXT_TRY;
	}
}
