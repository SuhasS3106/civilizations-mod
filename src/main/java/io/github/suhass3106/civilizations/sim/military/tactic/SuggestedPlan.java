package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.List;
import java.util.Map;

public record SuggestedPlan(String strategyId, Appeal.Reason reason, double chance) {
	public static final int MOST = 3;

	public static List<SuggestedPlan> of(CivWorldState state, MilitaryCatalog catalog, Map<String, Strategy> strategies,
			Personality personality, Army army) {
		KnownBattlefield known = Battles.battleOf(state, army.id)
			.map(battle -> KnownBattlefield.of(state, battle, army, catalog))
			.orElseGet(() -> KnownBattlefield.near(state, army, catalog));
		if (known.own() <= 0 || known.enemy() <= 0) {
			return List.of();
		}
		return Commander.ranked(state, catalog, strategies, personality, army, known).limit(MOST)
			.map(strategy -> new SuggestedPlan(strategy.id(), strategy.appeal().reason(personality, known), known.chance()))
			.toList();
	}
}
