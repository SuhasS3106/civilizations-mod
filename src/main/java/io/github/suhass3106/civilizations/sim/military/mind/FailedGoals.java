package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashMap;
import java.util.Map;

public final class FailedGoals<G> {
	public static final int RETRY_TICKS = 200;
	private static final double MOVED = 1.5;
	private static final double NEAR_THE_WAY = 8;

	private record Failure(Vec3d from, Vec3d to, long tick) {
		private boolean isNear(Vec3d block) {
			Vec3d way = to.subtract(from);
			double length = way.dot(way);
			double part = length == 0 ? 0 : Math.clamp(block.subtract(from).dot(way) / length, 0, 1);
			return from.lerp(to, part).subtract(block).length() <= NEAR_THE_WAY;
		}
	}

	private final Map<G, Failure> failures = new HashMap<>();

	public void fail(G goal, Vec3d from, Vec3d to, long tick) {
		failures.values().removeIf(failure -> tick - failure.tick >= RETRY_TICKS);
		failures.put(goal, new Failure(from, to, tick));
	}

	public boolean mayTry(G goal, Vec3d now, boolean flies, long tick) {
		Failure failure = failures.get(goal);
		if (failure == null) {
			return true;
		}
		boolean moved = !flies && failure.to.subtract(now).length() >= MOVED;
		if (moved || tick - failure.tick >= RETRY_TICKS) {
			failures.remove(goal);
			return true;
		}
		return false;
	}

	public void blockChanged(Vec3d block) {
		failures.values().removeIf(failure -> failure.isNear(block));
	}

	public void forget(G goal) {
		failures.remove(goal);
	}
}
