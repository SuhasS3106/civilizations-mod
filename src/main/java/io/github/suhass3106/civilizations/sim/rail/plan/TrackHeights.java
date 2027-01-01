package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.LockedRun;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackLine.Knot;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

final class TrackHeights {
	private static final double CUT_WEIGHT = 2.0;
	private static final double FILL_WEIGHT = 1.0;
	private static final int ITERATIONS = 50;
	private static final double EPSILON = 1e-6;

	private final double[] s;
	private final double[] ground;
	private final boolean[] pinned;
	private final double grade;
	private final double change;
	private final double[] y;

	private TrackHeights(List<Knot> knots, double scale) {
		s = knots.stream().mapToDouble(Knot::s).toArray();
		ground = knots.stream().mapToDouble(knot -> knot.at().y()).toArray();
		y = ground.clone();
		pinned = new boolean[y.length];
		knots.stream().filter(Knot::isLevel).forEach(knot -> pinned[knots.indexOf(knot)] = true);
		grade = RailSplineFitter.MAX_GRADE * scale;
		change = RailSplineFitter.MAX_GRADE_CHANGE_PER_BLOCK * scale;
	}

	static Optional<double[]> nearTheGround(List<Knot> knots, List<LockedRun> runs, double scale) {
		TrackHeights heights = new TrackHeights(knots, scale);
		return heights.withLevelBridges(knots, runs) ? Optional.of(heights.settled()) : Optional.empty();
	}

	static Optional<double[]> evenly(List<Knot> knots, List<LockedRun> runs, double scale) {
		TrackHeights heights = new TrackHeights(knots, scale);
		return heights.withLevelBridges(knots, runs) && heights.climbsEvenly() ? Optional.of(heights.y) : Optional.empty();
	}

	private boolean withLevelBridges(List<Knot> knots, List<LockedRun> runs) {
		int[] starts = runs.stream().mapToInt(run -> IntStream.range(0, knots.size())
			.filter(i -> knots.get(i).s() == run.startS()).findFirst().orElseThrow()).toArray();
		Optional<double[]> levels = levels(starts, runs);
		for (int k = 0; k < starts.length && levels.isPresent(); k++) {
			y[starts[k]] = levels.get()[k];
			y[starts[k] + 1] = levels.get()[k];
		}
		return levels.isPresent();
	}

	private boolean climbsEvenly() {
		int from = 0;
		for (int to = 1; to < y.length; to++) {
			if (pinned[to]) {
				if (!climbsEvenly(from, to)) {
					return false;
				}
				from = to;
			}
		}
		return true;
	}

	private boolean climbsEvenly(int from, int to) {
		double rise = y[to] - y[from];
		double span = s[to] - s[from];
		double discriminant = span * span - 4 * Math.abs(rise) / change;
		if (discriminant < 0) {
			return false;
		}
		double steepest = (span - Math.sqrt(discriminant)) * change / 2;
		for (int i = from + 1; i < to; i++) {
			y[i] = y[from] + Math.signum(rise) * climbed(s[i] - s[from], span, steepest);
		}
		return steepest <= grade;
	}

	private double climbed(double along, double span, double steepest) {
		double ramp = steepest / change;
		if (along < ramp) {
			return change * along * along / 2;
		}
		if (along > span - ramp) {
			double left = span - along;
			return steepest * (span - ramp) - change * left * left / 2;
		}
		return change * ramp * ramp / 2 + steepest * (along - ramp);
	}

	private Optional<double[]> levels(int[] starts, List<LockedRun> runs) {
		int last = y.length - 2;
		double[] distances = new double[starts.length + 1];
		for (int k = 0; k <= starts.length; k++) {
			distances[k] = s[k < starts.length ? starts[k] : last] - s[k == 0 ? 1 : starts[k - 1] + 1];
		}
		return BridgeRuns.levels(y[1], runs.stream().mapToDouble(LockedRun::flatY).toArray(),
			runs.stream().mapToDouble(LockedRun::lowestY).toArray(),
			runs.stream().mapToDouble(LockedRun::highestY).toArray(), distances, y[last], this::mostClimbBetweenLevels);
	}

	private double mostClimbBetweenLevels(double distance) {
		return EPSILON + 2 * mostClimbFromLevel(distance / 2);
	}

	static double steepestClimbFromLevel(double distance) {
		return mostClimbFromLevel(distance, RailSplineFitter.MAX_GRADE, RailSplineFitter.MAX_GRADE_CHANGE_PER_BLOCK);
	}

	private double mostClimbFromLevel(double distance) {
		return mostClimbFromLevel(distance, grade, change);
	}

	private static double mostClimbFromLevel(double distance, double grade, double change) {
		double ramp = grade / change;
		return distance < ramp ? change * distance * distance / 2 : grade * (distance - ramp / 2);
	}

	private double[] settled() {
		int[] before = new int[y.length];
		int[] after = new int[y.length];
		for (int i = 0; i < y.length; i++) {
			before[i] = pinned[i] ? i : before[i - 1];
		}
		for (int i = y.length - 1; i >= 0; i--) {
			after[i] = pinned[i] ? i : after[i + 1];
		}
		for (int round = 0; round < ITERATIONS; round++) {
			pullToTheGround();
			for (int i = 0; i < y.length; i++) {
				keepNearLevels(i, before[i], after[i]);
			}
			bendGently();
			for (int i = 0; i < y.length; i++) {
				keepNearNeighbour(i, i - 1);
			}
			for (int i = y.length - 1; i >= 0; i--) {
				keepNearNeighbour(i, i + 1);
			}
		}
		for (int round = 0; round < ITERATIONS; round++) {
			bendGently();
			for (int i = 0; i < y.length; i++) {
				keepNearLevels(i, before[i], after[i]);
			}
		}
		return y;
	}

	private void pullToTheGround() {
		for (int i = 0; i < y.length; i++) {
			if (!pinned[i]) {
				y[i] += 0.5 * (ground[i] > y[i] ? CUT_WEIGHT : FILL_WEIGHT) * (ground[i] - y[i]);
			}
		}
	}

	private void keepNearLevels(int i, int before, int after) {
		if (!pinned[i]) {
			double up = mostClimbFromLevel(s[i] - s[before]);
			double down = mostClimbFromLevel(s[after] - s[i]);
			keepBetween(i, Math.max(y[before] - up, y[after] - down), Math.min(y[before] + up, y[after] + down));
		}
	}

	private void keepNearNeighbour(int i, int neighbour) {
		if (!pinned[i]) {
			double most = grade * Math.abs(s[i] - s[neighbour]);
			keepBetween(i, y[neighbour] - most, y[neighbour] + most);
		}
	}

	private void keepBetween(int i, double low, double high) {
		y[i] = low > high ? (low + high) / 2 : Math.clamp(y[i], low, high);
	}

	private void bendGently() {
		for (int i = 0; i < y.length; i++) {
			if (!pinned[i]) {
				double before = s[i] - s[i - 1];
				double after = s[i + 1] - s[i];
				double straight = (y[i - 1] * after + y[i + 1] * before) / (before + after);
				double slack = change * before * after / 2;
				y[i] = Math.clamp(y[i], straight - slack, straight + slack);
			}
		}
	}
}
