package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;

public final class RailMaintenance {
	public static final double GAP_RADIUS = 3;
	private static final double ENEMY_REACH = 32;

	private RailMaintenance() {
	}

	public static void sabotage(CivWorldState state, Army army) {
		if (!army.isAboard() && !army.isInTheAir() && !state.rail.edges.isEmpty()) {
			Armies.soldiers(army).stream().filter(soldier -> soldier.state == SoldierState.READY)
				.forEach(soldier -> hit(state, army.kingdomId, soldier.position, 2));
		}
	}

	public static boolean hit(CivWorldState state, int attacker, Vec3d at, double radius) {
		boolean changed = false;
		for (RailEdge edge : state.rail.edges) {
			if (edge.kind != EdgeKind.MAIN || edge.status != EdgeStatus.ACTIVE || edge.segments.isEmpty()
					|| attacker != RailEdge.NONE && !Wars.isAtWarWithOwner(state, attacker, edge.ownerVillageId)) {
				continue;
			}
			if (edge.curves().stream().noneMatch(curve -> RailTrack.nearest(curve.segments(), at, radius).isPresent())) {
				continue;
			}
			double s = edge.spline().distanceNear(at);
			if (edge.gaps.stream().noneMatch(gap -> Math.abs(gap - s) < GAP_RADIUS)) {
				edge.gaps.add(s);
				edge.changedBeds.add(s);
				changed = true;
			}
		}
		return changed;
	}

	public static int repairBrokenBeds(CivWorldState state) {
		int repaired = 0;
		for (RailEdge edge : state.rail.edges) {
			for (int i = edge.gaps.size() - 1; i >= 0; i--) {
				double s = edge.gaps.get(i);
				if (safe(state, edge, s)) {
					edge.changedBeds.add(edge.gaps.remove(i));
					repaired++;
				}
			}
		}
		return repaired;
	}

	public static boolean safe(CivWorldState state, RailEdge edge, double s) {
		Vec3d at = edge.spline().sampleAt(s);
		return state.military.armies.stream()
			.filter(army -> Wars.isAtWarWithOwner(state, army.kingdomId, edge.ownerVillageId))
			.flatMap(army -> Armies.soldiers(army).stream())
			.noneMatch(soldier -> soldier.isAlive() && soldier.position.subtract(at).length() <= ENEMY_REACH);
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
