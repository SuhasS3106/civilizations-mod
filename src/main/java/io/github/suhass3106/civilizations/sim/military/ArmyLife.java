package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.tactic.Generals;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;

public final class ArmyLife {
	private ArmyLife() {
	}

	public static void step(CivWorldState state, BattleRules rules, long tick, long ticks) {
		if (state.military.armies.isEmpty()) {
			return;
		}
		Marches.advance(state, rules.catalog(), ticks);
		Supply.step(state, rules.catalog(), ticks);
		Generals.step(state);
		Strategies.step(state, rules.catalog(), rules.strategies(), tick, ticks);
	}

	public static void daily(CivWorldState state, BattleRules rules) {
		Pay.daily(state);
		Healing.daily(state);
		Horses.daily(state, rules.catalog());
		Rest.daily(state);
		Recruitment.daily(state, rules.catalog());
		Production.daily(state, rules.catalog());
	}
}
