package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;

public final class SeaSight {
	private static final String HIDDEN = "hidden";
	private static final String FINDS_HIDDEN = "finds_hidden";
	private static final int SEEN_AFTER_A_SHOT = 1200;

	private SeaSight() {
	}

	public static void showAfterAShot(CivWorldState state, Craft craft) {
		craft.seenUntil = state.lastTick + SEEN_AFTER_A_SHOT;
	}

	public static boolean sees(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Craft craft) {
		return craft.kingdomId == kingdomId || parameter(catalog, craft, HIDDEN) <= 0 || craft.seenUntil > state.lastTick
			|| state.military.crafts.stream().anyMatch(finder -> finder.kingdomId == kingdomId && !finder.crew.isEmpty()
				&& finder.motion.position().subtract(craft.motion.position()).horizontalLength()
					<= parameter(catalog, finder, FINDS_HIDDEN));
	}

	private static double parameter(MilitaryCatalog catalog, Craft craft, String name) {
		return catalog.unit(craft.typeId).map(type -> type.ai().parameters().getOrDefault(name, 0.0)).orElse(0.0);
	}
}
