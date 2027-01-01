package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.function.Predicate;

public final class RailMaintenance {
	public static final double GAP_RADIUS = 3;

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
				changed = true;
			}
		}
		return changed;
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
