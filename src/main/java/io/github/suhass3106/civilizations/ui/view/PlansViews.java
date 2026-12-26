package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.tactic.SuggestedPlan;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class PlansViews {
	private static final int PERCENT = 100;

	private PlansViews() {
	}

	public static ViewPart.PlansPart plans(CivWorldState state, Kingdom kingdom, MilitaryCatalog catalog,
			Map<String, Strategy> strategies) {
		if (kingdom == null) {
			return ViewPart.PlansPart.EMPTY;
		}
		List<Army> armies = state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdom.id && !army.garrison)
			.sorted(Comparator.comparing((Army army) -> army.name).thenComparingInt(army -> army.id))
			.toList();
		List<ViewPart.ArmyPlansRow> rows = new ArrayList<>();
		for (Army army : armies) {
			List<ViewPart.PlanRow> suggested = SuggestedPlan.of(state, catalog, strategies, kingdom.personality, army)
				.stream()
				.limit(SuggestedPlan.MOST)
				.map(plan -> new ViewPart.PlanRow(plan.strategyId(), plan.reason(),
					(int) Math.clamp(Math.round(plan.chance() * PERCENT), 0, PERCENT)))
				.toList();
			if (!suggested.isEmpty()) {
				rows.add(new ViewPart.ArmyPlansRow(army.id, army.name, suggested));
			}
		}
		return rows.isEmpty() ? ViewPart.PlansPart.EMPTY : new ViewPart.PlansPart(List.copyOf(rows));
	}
}
