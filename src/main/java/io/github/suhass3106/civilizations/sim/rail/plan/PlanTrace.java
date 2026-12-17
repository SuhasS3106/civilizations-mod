package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record PlanTrace(List<Point> points, double length) {
	private static final double STEP = 1;
	private static final double RADIUS_STEP = 0.5;
	private static final double EPSILON = 1e-6;

	public record Point(Vec3d at, double radius, double mapRadius, boolean steep) {
		public boolean tight() {
			return radius < RailSplineFitter.MIN_RADIUS;
		}

		public boolean tightOnTheMap() {
			return mapRadius < RailSplineFitter.MIN_RADIUS;
		}
	}

	public static PlanTrace of(List<CubicBezier3D> segments) {
		RailSpline spline = new RailSpline(segments);
		List<Point> points = new ArrayList<>();
		for (double s = 0; s + STEP <= spline.length(); s += STEP) {
			Vec3d here = spline.sampleAt(s);
			Vec3d next = spline.sampleAt(s + STEP);
			Vec3d[] around = around(spline, s);
			points.add(new Point(here, StationGeometry.radius(around[0], around[1], around[2]),
				StationGeometry.radius(flat(around[0]), flat(around[1]), flat(around[2])), steep(here, next)));
		}
		return new PlanTrace(List.copyOf(points), spline.length());
	}

	public long tightCount() {
		return points.stream().filter(Point::tight).count();
	}

	public long steepCount() {
		return points.stream().filter(Point::steep).count();
	}

	public Optional<Point> sharpest() {
		return points.stream().min(Comparator.comparingDouble(Point::radius));
	}

	private static Vec3d[] around(RailSpline spline, double s) {
		double from = Math.max(0, Math.min(s, spline.length() - 2 * RADIUS_STEP));
		return new Vec3d[] {spline.sampleAt(from), spline.sampleAt(from + RADIUS_STEP),
			spline.sampleAt(from + 2 * RADIUS_STEP)};
	}

	private static Vec3d flat(Vec3d p) {
		return new Vec3d(p.x(), 0, p.z());
	}

	private static boolean steep(Vec3d here, Vec3d next) {
		double run = Math.hypot(next.x() - here.x(), next.z() - here.z());
		return run > EPSILON && Math.abs(next.y() - here.y()) / run > RailSplineFitter.MAX_GRADE + EPSILON;
	}
}
