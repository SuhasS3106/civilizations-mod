package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;

public record BattleRules(MilitaryCatalog catalog, Calibration calibration, int frontLimit, int serverLimit) {
	public static final BattleRules NONE = new BattleRules(LoadedCatalog.EMPTY, Calibration.FIRST);

	public BattleRules(MilitaryCatalog catalog, Calibration calibration) {
		this(catalog, calibration, FarBattle.FRONT_LIMIT, Battles.SERVER_LIMIT);
	}
}
