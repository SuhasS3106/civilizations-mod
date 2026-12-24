package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PatrolRound {
	public static final double ARRIVED = 2.5;
	public static final int PAUSE_TICKS = 40;
	private static final long WALKING = -1;

	private record Step(int index, long arrivedTick) {
	}

	private final Map<SoldierId, Step> steps = new HashMap<>();
	private final FailedGoals<Vec3d> closed = new FailedGoals<>();

	public void cannotReach(Soldier soldier, Vec3d point, long tick) {
		closed.fail(point, soldier.position, point, tick);
	}

	public void blockChanged(Vec3d block) {
		closed.blockChanged(block);
	}

	public Map<SoldierId, Vec3d> places(List<Soldier> soldiers, List<Vec3d> points, long tick) {
		Map<SoldierId, Vec3d> places = new HashMap<>();
		if (points.isEmpty()) {
			return places;
		}
		steps.keySet().removeIf(id -> soldiers.stream().noneMatch(soldier -> soldier.id.equals(id)));
		for (Soldier soldier : soldiers) {
			Step step = steps.getOrDefault(soldier.id, new Step(soldier.id.citizenId(), WALKING));
			Step next = next(step, soldier, points, tick);
			steps.put(soldier.id, next);
			Vec3d point = points.get(Math.floorMod(next.index, points.size()));
			if (closed.mayTry(point, point, false, tick)) {
				places.put(soldier.id, point);
			}
		}
		return places;
	}

	private Step next(Step step, Soldier soldier, List<Vec3d> points, long tick) {
		Vec3d point = points.get(Math.floorMod(step.index, points.size()));
		if (point.subtract(soldier.position).horizontalLength() <= ARRIVED) {
			if (step.arrivedTick == WALKING) {
				return new Step(step.index, tick);
			}
			return tick - step.arrivedTick < PAUSE_TICKS ? step : open(step.index + 1, points, tick);
		}
		return closed.mayTry(point, point, false, tick) ? new Step(step.index, WALKING) : open(step.index + 1, points, tick);
	}

	private Step open(int from, List<Vec3d> points, long tick) {
		for (int i = from; i < from + points.size(); i++) {
			Vec3d point = points.get(Math.floorMod(i, points.size()));
			if (closed.mayTry(point, point, false, tick)) {
				return new Step(Math.floorMod(i, points.size()), WALKING);
			}
		}
		return new Step(from, WALKING);
	}
}
