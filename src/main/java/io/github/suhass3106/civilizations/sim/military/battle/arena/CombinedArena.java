package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.battle.BattleReport;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.FarBattle;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.tactic.Commander;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import java.util.Set;

public record CombinedArena(BattleRules rules, Set<Integer> withoutRequests, int mostSteps) {
	private static final int SIDES = 2;

	public CombinedArena(BattleRules rules, int mostSteps) {
		this(rules, Set.of(), mostSteps);
	}

	public CombinedArena withoutRequests(int side) {
		return new CombinedArena(rules, Set.of(side), mostSteps);
	}

	public int run(CivWorldState state, Battle battle) {
		for (int i = 0; i < mostSteps; i++) {
			long step = battle.doneStep + 1;
			long tick = step * FarBattle.STEP_TICKS;
			state.lastTick = tick;
			Commander.step(state, rules.catalog(), rules.strategies(), PlayerPlaces.NOBODY, tick, FarBattle.STEP_TICKS);
			Strategies.step(state, rules.catalog(), rules.strategies(), tick, FarBattle.STEP_TICKS);
			for (int side = 0; side < SIDES; side++) {
				if (!withoutRequests.contains(side)) {
					HelpRequests.step(state, rules.catalog(), battle, side, tick);
				}
			}
			BattleReport report = FarBattle.step(battle, state, rules.catalog(), rules.calibration(), step);
			if (report.over()) {
				return report.winnerSide();
			}
		}
		return ArenaResult.NOBODY;
	}
}
