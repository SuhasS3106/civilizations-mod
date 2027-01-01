package io.github.suhass3106.civilizations.sim.kingdom;

import java.util.Locale;

public enum FlagRefusal {
	NOT_THE_RULER,
	TOO_CLOSE,
	NO_KINGDOM,
	IN_A_BUILDING_AREA,
	NOT_ENOUGH_SETTLERS,
	NOT_IN_OVERWORLD,
	NOT_LOADED,
	NOT_ON_GROUND,
	WET_GROUND,
	UNEVEN_GROUND;

	public String textKey() {
		return "civilizations.flag.refused." + name().toLowerCase(Locale.ROOT);
	}
}
