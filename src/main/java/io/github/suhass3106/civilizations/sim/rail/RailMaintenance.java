package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;

public final class RailMaintenance {
	private RailMaintenance() {
	}

	public static boolean migrateIfNeeded(CivWorldState state) {
		boolean changed = false;
		if (state.worldPlanVersion < CivWorldState.WORLD_PLAN_VERSION) {
			state.worldPlanVersion = CivWorldState.WORLD_PLAN_VERSION;
			changed = true;
		}
		for (RailEdge edge : state.rail.edges) {
			if (edge.builtDistance <= 0 && edge.status == EdgeStatus.ACTIVE) {
				edge.builtDistance = edge.length();
				changed = true;
			}
		}
		return changed;
	}
}
