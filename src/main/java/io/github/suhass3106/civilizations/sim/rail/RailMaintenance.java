package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.function.Predicate;

public final class RailMaintenance {
	private RailMaintenance() {
	}

	public static int repairBrokenBeds(CivWorldState state, Predicate<Pos> isLoaded) {
		int repaired = 0;
		for (RailEdge edge : state.rail.edges) {
			if (edge.status == EdgeStatus.BLOCKED && isEdgeLoaded(edge, isLoaded)) {
				edge.status = EdgeStatus.ACTIVE;
				edge.blockedAt = null;
				repaired++;
			}
		}
		return repaired;
	}

	private static boolean isEdgeLoaded(RailEdge edge, Predicate<Pos> isLoaded) {
		if (edge.blockedAt != null) {
			return isLoaded.test(edge.blockedAt);
		}
		if (!edge.segments.isEmpty()) {
			Vec3d start = edge.segments.getFirst().p0();
			return isLoaded.test(new Pos((int) Math.floor(start.x()), (int) Math.floor(start.y()),
				(int) Math.floor(start.z())));
		}
		return false;
	}

	public static boolean migrateIfNeeded(CivWorldState state) {
		boolean changed = false;
		if (state.worldPlanVersion < CivWorldState.WORLD_PLAN_VERSION) {
			state.worldPlanVersion = CivWorldState.WORLD_PLAN_VERSION;
			changed = true;
		}
		for (RailEdge edge : state.rail.edges) {
			if (edge.builtDistance <= 0 && edge.status == EdgeStatus.ACTIVE && edge.laying == 0) {
				edge.builtDistance = edge.length();
				changed = true;
			}
		}
		return changed;
	}
}
