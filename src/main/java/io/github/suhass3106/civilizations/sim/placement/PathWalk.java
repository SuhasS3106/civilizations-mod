package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class PathWalk {
	public static final int SHORT_WALK = 32;
	private static final int LEG = 20;
	private static final int ON_THE_PATH = 6;

	private PathWalk() {
	}

	public static Optional<Pos> next(Collection<Pos> paths, Pos from, Pos target) {
		double distance = from.horizontalDistance(target);
		if (paths.isEmpty() || distance <= SHORT_WALK) {
			return Optional.empty();
		}
		Pos end = nearest(paths, target);
		if (end.horizontalDistance(target) >= distance) {
			return Optional.empty();
		}
		Map<Pos, Pos> towardsTheEnd = stepsTo(end, paths);
		Pos step = nearest(towardsTheEnd.keySet(), from);
		if (step.horizontalDistance(from) > ON_THE_PATH) {
			return step.horizontalDistance(target) < distance ? Optional.of(step.offset(0, 1, 0)) : Optional.empty();
		}
		int steps = 0;
		while (steps < LEG && !step.equals(end)) {
			step = towardsTheEnd.get(step);
			steps++;
		}
		return steps < LEG ? Optional.empty() : Optional.of(step.offset(0, 1, 0));
	}

	private static Pos nearest(Collection<Pos> blocks, Pos to) {
		return blocks.stream().min(Comparator.<Pos>comparingDouble(block -> block.horizontalDistance(to))
			.thenComparingInt(Pos::x).thenComparingInt(Pos::z)).orElseThrow();
	}

	private static Map<Pos, Pos> stepsTo(Pos end, Collection<Pos> paths) {
		Map<Pos, Pos> next = new HashMap<>();
		Deque<Pos> frontier = new ArrayDeque<>();
		next.put(end, end);
		frontier.add(end);
		while (!frontier.isEmpty()) {
			Pos block = frontier.poll();
			for (Pos side : block.neighbours4()) {
				for (int dy = -1; dy <= 1; dy++) {
					Pos beside = side.offset(0, dy, 0);
					if (!next.containsKey(beside) && paths.contains(beside)) {
						next.put(beside, block);
						frontier.add(beside);
					}
				}
			}
		}
		return next;
	}
}
