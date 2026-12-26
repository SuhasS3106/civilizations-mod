package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Set;

public final class RailMaintenance {
	public static final double MAX_GRADE = 0.12;
	public static final double MIN_CURVE_RADIUS = 16.0;
	public static final int MAX_ARCH_SPAN = 24;

	private RailMaintenance() {
	}

	public static boolean isGradeAllowed(Vec3d from, Vec3d to) {
		double horizontal = Math.hypot(to.x() - from.x(), to.z() - from.z());
		if (horizontal < 1e-6) {
			return Math.abs(to.y() - from.y()) < 1e-6;
		}
		return Math.abs(to.y() - from.y()) / horizontal <= MAX_GRADE;
	}

	public static boolean isCurveAllowed(double radius) {
		return radius >= MIN_CURVE_RADIUS;
	}

	public static int archPillarsNeeded(double span) {
		return span <= MAX_ARCH_SPAN ? 0 : (int) Math.ceil(span / MAX_ARCH_SPAN) - 1;
	}

	public static boolean crossesRoad(Pos trackPos, Set<Pos> roadNetwork) {
		return roadNetwork.contains(trackPos)
			|| roadNetwork.contains(new Pos(trackPos.x(), trackPos.y() - 1, trackPos.z()));
	}

	public static int repairBrokenBeds(CivWorldState state) {
		int repaired = 0;
		for (RailEdge edge : state.rail.edges) {
			if (edge.status == EdgeStatus.BLOCKED) {
				edge.status = EdgeStatus.ACTIVE;
				repaired++;
			}
		}
		return repaired;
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
