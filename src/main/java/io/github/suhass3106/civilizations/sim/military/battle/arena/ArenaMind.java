package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;

public interface ArenaMind {
	ActionKind act(ArenaView view);

	default int decisionTicks() {
		return Arena.DECISION_TICKS;
	}
}
