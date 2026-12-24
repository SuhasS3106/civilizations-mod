package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import java.util.List;

public record ArenaSetup(ArenaGround ground, List<Start> red, List<Start> blue, int mostTicks) {
	public record Start(double x, double z, CombatValues combat, boolean ranged, int ammunition, double speed) {
	}

	public ArenaSetup {
		red = List.copyOf(red);
		blue = List.copyOf(blue);
	}
}
