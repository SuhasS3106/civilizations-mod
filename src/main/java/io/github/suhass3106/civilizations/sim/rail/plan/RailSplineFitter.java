package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RailSplineFitter {
	public static final double MAX_GRADE = 0.10;
	public static final double MIN_RADIUS = 24;
	public static final double MAX_GRADE_CHANGE_PER_BLOCK = 0.0025;
	public static final double LEAD_OUT = 16;
	public static final double CUT_WEIGHT = 2.0;
	public static final double FILL_WEIGHT = 1.0;

	private static final double[] TOLERANCES = {8, 4, 0};
	private static final double[] GRADE_SCALES = {1.0, 0.85, 0.7, 0.55, 0.4};
	private static final int HEIGHT_ITERATIONS = 50;
	private static final int RADIUS_TRIES = 20;
	private static final double CHORD_STEP = 4;
	private static final double OCEAN_STEP = 2;
	private static final double RADIUS_STEP = 0.5;
	private static final double GRADE_CHANGE_WINDOW = 8;
	private static final double EPSILON = 1e-6;
	private static final double TANGENT_LIMIT = 1.5;
	private static final double LEAD_OUT_HANDLE = 0.4;
	private static final double BRIDGE_DEPTH = 4;
	private static final double EARTHWORK_MIN = 1;

	private RailSplineFitter() {
	}

	public static Optional<FitResult> fit(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe) {
		List<Vec3d> base = basePoints(start, startOut, end, endOut, path);
		for (double tolerance : TOLERANCES) {
			List<Vec3d> points = simplify(base, tolerance, probe);
			Optional<List<CubicBezier3D>> segments = shape(points, startOut, endOut, probe);
			if (segments.isPresent() && !crossesOcean(new RailSpline(segments.get()), probe)) {
				return Optional.of(measure(segments.get(), probe));
			}
		}
		return Optional.empty();
	}

	private static List<Vec3d> basePoints(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path) {
		List<Vec3d> points = new ArrayList<>();
		points.add(start);
		points.add(start.add(startOut.vector().scale(LEAD_OUT)));
		for (int i = 1; i < path.size() - 1; i++) {
			Waypoint w = path.get(i);
			points.add(new Vec3d(w.x(), w.groundY(), w.z()));
		}
		points.add(end.add(endOut.vector().scale(LEAD_OUT)));
		points.add(end);
		return points;
	}

	private static List<Vec3d> simplify(List<Vec3d> points, double tolerance, TerrainProbe probe) {
		int last = points.size() - 2;
		boolean[] keep = new boolean[points.size()];
		keep[0] = true;
		keep[1] = true;
		keep[last] = true;
		keep[last + 1] = true;
		douglasPeucker(points, 1, last, tolerance, keep, probe);
		List<Vec3d> result = new ArrayList<>();
		for (int i = 0; i < points.size(); i++) {
			if (keep[i]) {
				result.add(points.get(i));
			}
		}
		return result;
	}

	private static void douglasPeucker(List<Vec3d> points, int lo, int hi, double tolerance, boolean[] keep,
		TerrainProbe probe) {
		if (hi - lo < 2) {
			return;
		}
		int farthest = lo + 1;
		double max = -1;
		for (int i = lo + 1; i < hi; i++) {
			double d = distanceToSegment(points.get(i), points.get(lo), points.get(hi));
			if (d > max) {
				max = d;
				farthest = i;
			}
		}
		if (max <= tolerance && chordClear(points.get(lo), points.get(hi), probe)) {
			return;
		}
		keep[farthest] = true;
		douglasPeucker(points, lo, farthest, tolerance, keep, probe);
		douglasPeucker(points, farthest, hi, tolerance, keep, probe);
	}

	private static double distanceToSegment(Vec3d p, Vec3d a, Vec3d b) {
		double abx = b.x() - a.x();
		double abz = b.z() - a.z();
		double lengthSquared = abx * abx + abz * abz;
		double t = lengthSquared == 0 ? 0 : ((p.x() - a.x()) * abx + (p.z() - a.z()) * abz) / lengthSquared;
		t = Math.max(0, Math.min(1, t));
		return Math.hypot(p.x() - (a.x() + abx * t), p.z() - (a.z() + abz * t));
	}

	private static boolean chordClear(Vec3d a, Vec3d b, TerrainProbe probe) {
		double length = Math.hypot(b.x() - a.x(), b.z() - a.z());
		int steps = (int) Math.ceil(length / CHORD_STEP);
		for (int k = 0; k <= steps; k++) {
			Vec3d p = a.lerp(b, steps == 0 ? 0 : (double) k / steps);
			if (probe.ocean((int) Math.floor(p.x()), (int) Math.floor(p.z()))) {
				return false;
			}
		}
		return true;
	}

	private static Optional<List<CubicBezier3D>> shape(List<Vec3d> original, CardinalDir startOut, CardinalDir endOut,
		TerrainProbe probe) {
		List<Vec3d> points = new ArrayList<>(original);
		for (int attempt = 0; attempt < RADIUS_TRIES; attempt++) {
			boolean tooSharp = false;
			for (double scale : GRADE_SCALES) {
				double[] heights = heights(points, scale, probe);
				if (heights == null) {
					return Optional.empty();
				}
				List<CubicBezier3D> segments = segments(withHeights(points, heights), startOut, endOut);
				RailSpline spline = new RailSpline(segments);
				if (StationGeometry.minRadius(spline, RADIUS_STEP) < MIN_RADIUS) {
					tooSharp = true;
					break;
				}
				if (gradesAreGentle(spline)) {
					return Optional.of(segments);
				}
			}
			if (!tooSharp || !removeSharpest(points, probe)) {
				return Optional.empty();
			}
		}
		return Optional.empty();
	}

	private static boolean removeSharpest(List<Vec3d> points, TerrainProbe probe) {
		int worst = -1;
		double worstCos = 1;
		for (int i = 2; i < points.size() - 2; i++) {
			Vec3d in = points.get(i).subtract(points.get(i - 1));
			Vec3d out = points.get(i + 1).subtract(points.get(i));
			double lengths = Math.hypot(in.x(), in.z()) * Math.hypot(out.x(), out.z());
			double cos = lengths == 0 ? -1 : (in.x() * out.x() + in.z() * out.z()) / lengths;
			if (cos < worstCos && chordClear(points.get(i - 1), points.get(i + 1), probe)) {
				worstCos = cos;
				worst = i;
			}
		}
		if (worst < 0) {
			return false;
		}
		points.remove(worst);
		return true;
	}

	private static List<Vec3d> withHeights(List<Vec3d> points, double[] heights) {
		List<Vec3d> result = new ArrayList<>();
		for (int i = 0; i < points.size(); i++) {
			result.add(new Vec3d(points.get(i).x(), heights[i], points.get(i).z()));
		}
		return result;
	}

	private static double[] heights(List<Vec3d> points, double scale, TerrainProbe probe) {
		int n = points.size();
		double grade = MAX_GRADE * scale;
		double change = MAX_GRADE_CHANGE_PER_BLOCK * scale;
		double[] y = new double[n];
		double[] ground = new double[n];
		for (int i = 0; i < n; i++) {
			ground[i] = points.get(i).y();
			y[i] = ground[i];
		}
		y[0] = points.get(0).y();
		y[1] = y[0];
		y[n - 1] = points.get(n - 1).y();
		y[n - 2] = y[n - 1];
		double[] d = new double[n - 1];
		for (int i = 0; i < n - 1; i++) {
			d[i] = Math.max(EPSILON, Math.hypot(points.get(i + 1).x() - points.get(i).x(),
				points.get(i + 1).z() - points.get(i).z()));
		}
		double[] fromStart = new double[n];
		for (int i = 2; i < n; i++) {
			fromStart[i] = fromStart[i - 1] + d[i - 1];
		}
		double[] toEnd = new double[n];
		for (int i = n - 3; i >= 0; i--) {
			toEnd[i] = toEnd[i + 1] + d[i];
		}
		if (Math.abs(y[n - 2] - y[1]) > grade * fromStart[n - 2] + EPSILON) {
			return null;
		}
		for (int it = 0; it < HEIGHT_ITERATIONS; it++) {
			for (int i = 2; i < n - 2; i++) {
				double weight = ground[i] > y[i] ? CUT_WEIGHT : FILL_WEIGHT;
				y[i] += 0.5 * weight * (ground[i] - y[i]);
			}
			clampGrade(y, d, fromStart, toEnd, grade);
			clampChange(y, d, change);
			clampGrade(y, d, fromStart, toEnd, grade);
		}
		return y;
	}

	private static void clampGrade(double[] y, double[] d, double[] fromStart, double[] toEnd, double grade) {
		int n = y.length;
		for (int i = 2; i < n - 2; i++) {
			double lo = Math.max(y[i - 1] - grade * d[i - 1], y[n - 2] - grade * toEnd[i]);
			double hi = Math.min(y[i - 1] + grade * d[i - 1], y[n - 2] + grade * toEnd[i]);
			y[i] = Math.max(lo, Math.min(hi, y[i]));
		}
		for (int i = n - 3; i >= 2; i--) {
			double lo = Math.max(y[i + 1] - grade * d[i], y[1] - grade * fromStart[i]);
			double hi = Math.min(y[i + 1] + grade * d[i], y[1] + grade * fromStart[i]);
			y[i] = Math.max(lo, Math.min(hi, y[i]));
		}
	}

	private static void clampChange(double[] y, double[] d, double change) {
		for (int i = 2; i < y.length - 2; i++) {
			double before = d[i - 1];
			double after = d[i];
			double straight = (y[i - 1] * after + y[i + 1] * before) / (before + after);
			double slack = change * (before + after) / 2 / (1 / before + 1 / after);
			y[i] = straight + Math.max(-slack, Math.min(slack, y[i] - straight));
		}
	}

	private static List<CubicBezier3D> segments(List<Vec3d> p, CardinalDir startOut, CardinalDir endOut) {
		int n = p.size();
		Vec3d startDir = startOut.vector();
		Vec3d endDir = endOut.vector().scale(-1);
		double[] d = new double[n - 1];
		for (int i = 0; i < n - 1; i++) {
			d[i] = p.get(i + 1).subtract(p.get(i)).length();
		}
		Vec3d[] in = new Vec3d[n];
		Vec3d[] out = new Vec3d[n];
		for (int i = 2; i < n - 2; i++) {
			Vec3d raw = p.get(i + 1).subtract(p.get(i - 1)).scale(0.5);
			double limit = TANGENT_LIMIT * Math.min(d[i - 1], d[i]);
			Vec3d handle = (raw.length() > limit ? raw.normalize().scale(limit) : raw).scale(1.0 / 3);
			in[i] = handle;
			out[i] = handle;
		}
		out[0] = startDir.scale(d[0] / 3);
		in[1] = startDir.scale(d[0] / 3);
		out[1] = startDir.scale(d[1] * LEAD_OUT_HANDLE);
		in[n - 2] = endDir.scale(d[n - 3] * LEAD_OUT_HANDLE);
		out[n - 2] = endDir.scale(d[n - 2] / 3);
		in[n - 1] = endDir.scale(d[n - 2] / 3);
		List<CubicBezier3D> result = new ArrayList<>();
		for (int i = 0; i < n - 1; i++) {
			result.add(new CubicBezier3D(p.get(i), p.get(i).add(out[i]), p.get(i + 1).subtract(in[i + 1]),
				p.get(i + 1)));
		}
		return result;
	}

	private static boolean gradesAreGentle(RailSpline spline) {
		int count = (int) Math.floor(spline.length());
		double[] grade = new double[count];
		for (int k = 0; k < count; k++) {
			Vec3d a = spline.sampleAt(k);
			Vec3d b = spline.sampleAt(k + 1);
			double run = Math.hypot(b.x() - a.x(), b.z() - a.z());
			grade[k] = run < EPSILON ? 0 : (b.y() - a.y()) / run;
			if (Math.abs(grade[k]) > MAX_GRADE + EPSILON) {
				return false;
			}
		}
		int window = (int) GRADE_CHANGE_WINDOW;
		double allowed = MAX_GRADE_CHANGE_PER_BLOCK * GRADE_CHANGE_WINDOW + EPSILON;
		for (int k = 0; k + window < count; k++) {
			if (Math.abs(grade[k + window] - grade[k]) > allowed) {
				return false;
			}
		}
		return true;
	}

	private static boolean crossesOcean(RailSpline spline, TerrainProbe probe) {
		for (double s = LEAD_OUT; s <= spline.length() - LEAD_OUT; s += OCEAN_STEP) {
			Vec3d p = spline.sampleAt(s);
			if (probe.ocean((int) Math.floor(p.x()), (int) Math.floor(p.z()))) {
				return true;
			}
		}
		return false;
	}

	private static FitResult measure(List<CubicBezier3D> segments, TerrainProbe probe) {
		RailSpline spline = new RailSpline(segments);
		double earthwork = 0;
		double bridge = 0;
		for (double s = 0; s <= spline.length(); s += 1) {
			Vec3d p = spline.sampleAt(s);
			int x = (int) Math.floor(p.x());
			int z = (int) Math.floor(p.z());
			double gap = probe.groundY(x, z) - p.y();
			if (Math.abs(gap) > EARTHWORK_MIN) {
				earthwork += Math.abs(gap);
			}
			if (-gap > BRIDGE_DEPTH || probe.river(x, z)) {
				bridge += 1;
			}
		}
		return new FitResult(segments, earthwork, bridge);
	}
}
