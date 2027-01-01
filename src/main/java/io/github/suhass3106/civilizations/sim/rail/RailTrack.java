package io.github.suhass3106.civilizations.sim.rail;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record RailTrack(List<List<CubicBezier3D>> lines, List<Vec3d> gaps) {
	public RailTrack(List<List<CubicBezier3D>> lines) {
		this(lines, List.of());
	}

	public static final RailTrack NONE = new RailTrack(List.of());
	private static final int SAMPLES = 16;
	private static final int REFINEMENTS = 36;
	private static final double HOP = 1;
	private static final double LOOK = 4;
	private static final double TOUCH = 0.3;
	private static final double SMALLEST = 1e-3;
	private static final double SWITCH_DEGREES = 35;

	public record Spot(Vec3d place, Vec3d way, double distance) {
	}

	public record Walk(Vec3d place, Vec3d way, boolean isAtTheEnd) {
	}

	public static RailTrack of(RailNetwork network) {
		var curves = network.openCurves();
		return new RailTrack(curves.stream().map(curve -> curve.spline().segments()).toList(),
			curves.stream().flatMap(curve -> curve.edge().gaps.stream()
				.map(s -> curve.spline().sampleAt(curve.edge().distanceOn(curve.lane(), s)))).toList());
	}

	public Optional<Spot> nearest(Vec3d at, double reach) {
		return lines.stream().flatMap(line -> nearest(line, at, reach).stream())
			.min(Comparator.comparingDouble(Spot::distance));
	}

	public Walk walk(Vec3d from, Vec3d direction, double distance, double turn) {
		Vec3d place = from;
		Vec3d way = direction.normalize();
		double left = distance;
		while (left > SMALLEST) {
			double hop = Math.min(HOP, left);
			Vec3d here = place;
			Vec3d ahead = place.add(way.scale(hop));
			Vec3d chosen = place.add(turned(way, turn * SWITCH_DEGREES).scale(LOOK));
			Optional<Spot> next = lines.stream().filter(line -> nearest(line, here, TOUCH).isPresent())
				.min(Comparator.comparingDouble(line -> away(line, turn == 0 ? ahead : chosen)))
				.flatMap(line -> nearest(line, ahead, hop + TOUCH));
			double progress = next.map(spot -> spot.place().subtract(here).length()).orElse(0.0);
			if (progress < SMALLEST || next.get().place().subtract(here).dot(way) <= 0
					|| gaps.stream().anyMatch(gap -> gap.subtract(next.get().place()).length() < RailMaintenance.GAP_RADIUS
						&& gap.subtract(next.get().place()).length() < gap.subtract(here).length())) {
				return new Walk(place, way, true);
			}
			way = next.get().way().dot(way) < 0 ? next.get().way().scale(-1) : next.get().way();
			place = next.get().place();
			left -= progress;
		}
		return new Walk(place, way, false);
	}

	private static double away(List<CubicBezier3D> line, Vec3d at) {
		return nearest(line, at, 2 * LOOK).map(Spot::distance).orElse(Double.POSITIVE_INFINITY);
	}

	private static Vec3d turned(Vec3d way, double degrees) {
		double radians = Math.toRadians(degrees);
		double cos = Math.cos(radians);
		double sin = Math.sin(radians);
		return new Vec3d(way.x() * cos - way.z() * sin, way.y(), way.x() * sin + way.z() * cos);
	}

	static Optional<Spot> nearest(List<CubicBezier3D> line, Vec3d at, double reach) {
		return line.stream().filter(segment -> isNear(segment, at, reach)).map(segment -> nearest(segment, at))
			.filter(spot -> spot.distance() <= reach).min(Comparator.comparingDouble(Spot::distance));
	}

	private static boolean isNear(CubicBezier3D segment, Vec3d at, double reach) {
		return isBetween(at.x(), reach, segment.p0().x(), segment.p1().x(), segment.p2().x(), segment.p3().x())
			&& isBetween(at.y(), reach, segment.p0().y(), segment.p1().y(), segment.p2().y(), segment.p3().y())
			&& isBetween(at.z(), reach, segment.p0().z(), segment.p1().z(), segment.p2().z(), segment.p3().z());
	}

	private static boolean isBetween(double value, double reach, double a, double b, double c, double d) {
		return value >= Math.min(Math.min(a, b), Math.min(c, d)) - reach
			&& value <= Math.max(Math.max(a, b), Math.max(c, d)) + reach;
	}

	private static Spot nearest(CubicBezier3D segment, Vec3d at) {
		int best = 0;
		for (int sample = 1; sample <= SAMPLES; sample++) {
			if (away(segment, sample, at) < away(segment, best, at)) {
				best = sample;
			}
		}
		double low = Math.max(0, best - 1.0) / SAMPLES;
		double high = Math.min(SAMPLES, best + 1.0) / SAMPLES;
		for (int i = 0; i < REFINEMENTS; i++) {
			double third = (high - low) / 3;
			if (segment.point(low + third).subtract(at).length() < segment.point(high - third).subtract(at).length()) {
				high -= third;
			} else {
				low += third;
			}
		}
		double t = (low + high) / 2;
		Vec3d place = segment.point(t);
		return new Spot(place, segment.derivative(t).normalize(), place.subtract(at).length());
	}

	private static double away(CubicBezier3D segment, int sample, Vec3d at) {
		return segment.point((double) sample / SAMPLES).subtract(at).length();
	}
}
