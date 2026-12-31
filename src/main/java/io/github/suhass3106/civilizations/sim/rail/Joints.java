package io.github.suhass3106.civilizations.sim.rail;

import java.util.List;
import java.util.stream.Stream;

public record Joints(List<Range> ranges) {
	public static final Joints NONE = new Joints(List.of());
	private static final int LANES_TO_PASS = 2;
	private static final double SHORTEST_RAMP = 40;
	private static final double RAMP_FOR_EACH_MORE_LANE = 10;
	private static final double END_SLACK = 1e-3;

	public Joints {
		ranges = List.copyOf(ranges);
	}

	public boolean isEmpty() {
		return ranges.isEmpty();
	}

	public int lanes(int tracks) {
		return isEmpty() ? tracks : Math.max(tracks, LANES_TO_PASS);
	}

	public static double ramp(int lanes) {
		return SHORTEST_RAMP + RAMP_FOR_EACH_MORE_LANE * (lanes - LANES_TO_PASS);
	}

	public double apart(double s, double length, int lanes) {
		return ranges.stream().filter(range -> range.contains(s)).mapToDouble(range -> {
			double fromTheStart = range.start() <= END_SLACK ? Double.POSITIVE_INFINITY : s - range.start();
			double fromTheEnd = range.end() >= length - END_SLACK ? Double.POSITIVE_INFINITY : range.end() - s;
			double share = Math.min(1, Math.min(fromTheStart, fromTheEnd) / ramp(lanes));
			return 1 - share * share * (3 - 2 * share);
		}).min().orElse(1);
	}

	public RailSpline track(RailSpline first, double across, int lanes) {
		double ramp = ramp(lanes);
		List<Double> cuts = ranges.stream().flatMap(range -> Stream.of(range.start(), range.start() + ramp / 2,
			range.start() + ramp, range.end() - ramp, range.end() - ramp / 2, range.end())).toList();
		return first.beside(s -> across * apart(s, first.length(), lanes), cuts);
	}
}
