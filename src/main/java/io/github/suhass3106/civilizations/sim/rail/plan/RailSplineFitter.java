package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.LockedRun;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public final class RailSplineFitter {
	public static final double MAX_GRADE = 0.15;
	public static final double MIN_RADIUS = 24;
	public static final double MAX_GRADE_CHANGE_PER_BLOCK = 0.0025;
	public static final double LEAD_OUT = 16;
	public static final double CUT_WEIGHT = 2.0;
	public static final double FILL_WEIGHT = 1.0;
	public static final String CURVE_TOO_TIGHT = "curve too tight";
	public static final String CROSSES_OCEAN = "curve crosses ocean";
	public static final String BRIDGE_HEIGHTS = "bridge heights do not meet";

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
	private static final int DEFAULT_CANTILEVER_MIN_LENGTH = 16;
	private static final int MAX_RUN_DROPS = 3;
	private static final double PASS2_STEP = 16;
	private static final double SPAN_STEP = 0.25;

	private RailSplineFitter() {
	}

	record Flat(double x, double z) {
		static Flat of(Vec3d p) {
			return new Flat(p.x(), p.z());
		}
	}

	record Fixed(Vec3d direction, double flatY, double slopeY, boolean runStart) {
	}

	record Shaped(List<CubicBezier3D> segments, FailureKind kind, String failure, List<CubicBezier3D> tried) {
		static Shaped fitted(List<CubicBezier3D> segments) {
			return new Shaped(segments, null, null, segments);
		}

		static Shaped failed(FailureKind kind, String reason, List<CubicBezier3D> tried) {
			return new Shaped(null, kind, reason, tried);
		}

		Shaped triedAs(List<CubicBezier3D> other) {
			return new Shaped(segments, kind, failure, other);
		}

		boolean fits() {
			return segments != null;
		}
	}

	public static Optional<FitResult> fit(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe) {
		return fit(start, startOut, end, endOut, path, probe, Set.of(), DEFAULT_CANTILEVER_MIN_LENGTH);
	}

	public static Optional<FitResult> fit(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe, Set<Long> closedCells, int cantileverMinLength) {
		return attempt(start, startOut, end, endOut, path, probe, closedCells, cantileverMinLength).fitIfAny();
	}

	public static FitOutcome attempt(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe, Set<Long> closedCells, int cantileverMinLength) {
		return attempt(start, startOut, end, endOut, path, probe, closedCells, cantileverMinLength, false);
	}

	static FitOutcome attemptSmooth(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe, Set<Long> closedCells, int cantileverMinLength) {
		return attempt(start, startOut, end, endOut, path, probe, closedCells, cantileverMinLength, true);
	}

	private static FitOutcome attempt(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe, Set<Long> closedCells, int cantileverMinLength, boolean smooth) {
		FitOutcome outcome = fitLine(start, startOut, end, endOut, path, probe, closedCells, cantileverMinLength, smooth);
		if (outcome instanceof FitOutcome.Fitted fitted
			&& !RoadCrossings.allAllowed(new RailSpline(fitted.fit().segments()), probe)) {
			return new FitOutcome.Unfit(FailureKind.CROSSES_ROAD, RoadCrossings.BAD_HEIGHT, fitted.fit().segments());
		}
		return outcome;
	}

	private static FitOutcome fitLine(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		List<Waypoint> path, TerrainProbe probe, Set<Long> closedCells, int cantileverMinLength, boolean smooth) {
		Shaped pass1 = fitPoints(basePoints(start, startOut, end, endOut, path), Map.of(), startOut, endOut, probe,
			false, smooth);
		if (!pass1.fits()) {
			return new FitOutcome.Unfit(pass1.kind(), pass1.failure(), pass1.tried());
		}
		RailSpline spline = new RailSpline(pass1.segments());
		List<LockedRun> runs = new ArrayList<>(BridgeRuns.resolve(BridgeRuns.stretches(spline, probe).stream()
			.flatMap(s -> BridgeRuns.align(s, spline, probe, closedCells, startOut, endOut).stream())
			.toList()));
		for (int drops = 0; drops <= MAX_RUN_DROPS && !runs.isEmpty(); drops++) {
			Shaped pass2 = fitPoints(pass2Points(start, startOut, end, endOut, spline, probe, runs), fixedPoints(runs),
				startOut, endOut, probe, true, smooth);
			if (pass2.fits()) {
				return new FitOutcome.Fitted(measure(pass2.segments(), probe, runs, cantileverMinLength));
			}
			runs.remove(runs.stream().min(Comparator.comparingDouble(LockedRun::length)).orElseThrow());
		}
		return new FitOutcome.Fitted(measure(pass1.segments(), probe, List.of(), cantileverMinLength));
	}

	public static double trackToClimb(double rise) {
		return rise / MAX_GRADE + MAX_GRADE / MAX_GRADE_CHANGE_PER_BLOCK + 2 * LEAD_OUT;
	}

	private static Shaped fitPoints(List<Vec3d> base, Map<Flat, Fixed> fixed, CardinalDir startOut,
		CardinalDir endOut, TerrainProbe probe, boolean riverBlocksChords, boolean smooth) {
		Shaped last = Shaped.failed(FailureKind.CURVE_TOO_TIGHT, CURVE_TOO_TIGHT, List.of());
		List<CubicBezier3D> firstTry = null;
		for (double tolerance : TOLERANCES) {
			List<Vec3d> points = simplify(base, tolerance, probe, fixed, riverBlocksChords);
			Shaped shaped = shape(points, fixed, startOut, endOut, probe, riverBlocksChords, smooth);
			if (shaped.fits() && !crossesOcean(new RailSpline(shaped.segments()), probe)) {
				return shaped;
			}
			last = shaped.fits() ? Shaped.failed(FailureKind.OTHER, CROSSES_OCEAN, shaped.segments()) : shaped;
			if (firstTry == null) {
				firstTry = last.tried();
			}
		}
		return last.triedAs(firstTry);
	}

	private static List<Vec3d> pass2Points(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		RailSpline pass1, TerrainProbe probe, List<LockedRun> runs) {
		TreeMap<Double, Vec3d> middle = new TreeMap<>();
		for (double s = LEAD_OUT + PASS2_STEP; s <= pass1.length() - LEAD_OUT - PASS2_STEP; s += PASS2_STEP) {
			double at = s;
			if (runs.stream().noneMatch(r -> at >= r.startS() - PASS2_STEP && at <= r.endS() + PASS2_STEP)) {
				Vec3d p = pass1.sampleAt(s);
				middle.put(s, new Vec3d(p.x(), probe.groundY((int) Math.floor(p.x()), (int) Math.floor(p.z())), p.z()));
			}
		}
		for (LockedRun run : runs) {
			middle.put(run.startS(), run.start());
			middle.put(run.endS(), run.end());
		}
		List<Vec3d> points = new ArrayList<>();
		points.add(start);
		points.add(start.add(startOut.vector().scale(LEAD_OUT)));
		points.addAll(middle.values());
		points.add(end.add(endOut.vector().scale(LEAD_OUT)));
		points.add(end);
		return points;
	}

	private static Map<Flat, Fixed> fixedPoints(List<LockedRun> runs) {
		Map<Flat, Fixed> fixed = new HashMap<>();
		for (LockedRun run : runs) {
			Vec3d direction = run.axis().vector();
			fixed.put(Flat.of(run.start()), new Fixed(direction, run.flatY(), run.start().y(), true));
			fixed.put(Flat.of(run.end()), new Fixed(direction, run.flatY(), run.end().y(), false));
		}
		return fixed;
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

	static List<Vec3d> simplify(List<Vec3d> points, double tolerance, TerrainProbe probe, Map<Flat, Fixed> fixed,
		boolean riverBlocksChords) {
		int last = points.size() - 2;
		boolean[] keep = new boolean[points.size()];
		keep[0] = true;
		keep[1] = true;
		keep[last] = true;
		keep[last + 1] = true;
		for (int i = 0; i < points.size(); i++) {
			keep[i] |= fixed.containsKey(Flat.of(points.get(i)));
		}
		int lo = 1;
		for (int hi = 2; hi <= last; hi++) {
			if (keep[hi]) {
				douglasPeucker(points, lo, hi, tolerance, keep, probe, riverBlocksChords);
				lo = hi;
			}
		}
		List<Vec3d> result = new ArrayList<>();
		for (int i = 0; i < points.size(); i++) {
			if (keep[i]) {
				result.add(points.get(i));
			}
		}
		return result;
	}

	private static void douglasPeucker(List<Vec3d> points, int lo, int hi, double tolerance, boolean[] keep,
		TerrainProbe probe, boolean riverBlocksChords) {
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
		if (max <= tolerance && chordClear(points.get(lo), points.get(hi), probe, riverBlocksChords)) {
			return;
		}
		keep[farthest] = true;
		douglasPeucker(points, lo, farthest, tolerance, keep, probe, riverBlocksChords);
		douglasPeucker(points, farthest, hi, tolerance, keep, probe, riverBlocksChords);
	}

	private static double distanceToSegment(Vec3d p, Vec3d a, Vec3d b) {
		double abx = b.x() - a.x();
		double abz = b.z() - a.z();
		double lengthSquared = abx * abx + abz * abz;
		double t = lengthSquared == 0 ? 0 : ((p.x() - a.x()) * abx + (p.z() - a.z()) * abz) / lengthSquared;
		t = Math.max(0, Math.min(1, t));
		return Math.hypot(p.x() - (a.x() + abx * t), p.z() - (a.z() + abz * t));
	}

	private static boolean chordClear(Vec3d a, Vec3d b, TerrainProbe probe, boolean riverBlocksChords) {
		double length = Math.hypot(b.x() - a.x(), b.z() - a.z());
		int steps = (int) Math.ceil(length / CHORD_STEP);
		for (int k = 0; k <= steps; k++) {
			Vec3d p = a.lerp(b, steps == 0 ? 0 : (double) k / steps);
			int x = (int) Math.floor(p.x());
			int z = (int) Math.floor(p.z());
			if (probe.ocean(x, z) || riverBlocksChords && probe.river(x, z)) {
				return false;
			}
		}
		return true;
	}

	static Shaped shape(List<Vec3d> original, Map<Flat, Fixed> fixed, CardinalDir startOut, CardinalDir endOut,
		TerrainProbe probe, boolean riverBlocksChords) {
		return shape(original, fixed, startOut, endOut, probe, riverBlocksChords, false);
	}

	static Shaped shape(List<Vec3d> original, Map<Flat, Fixed> fixed, CardinalDir startOut, CardinalDir endOut,
		TerrainProbe probe, boolean riverBlocksChords, boolean smooth) {
		List<Vec3d> points = new ArrayList<>(original);
		List<CubicBezier3D> firstTry = null;
		for (int attempt = 0; attempt < RADIUS_TRIES; attempt++) {
			boolean tooSharp = false;
			RailSpline spline = null;
			for (double scale : GRADE_SCALES) {
				double[] heights = heights(points, scale, fixed);
				if (heights == null) {
					List<CubicBezier3D> ground = firstTry != null ? firstTry
						: segments(points, startOut, endOut, runStarts(points, fixed), smooth);
					return fixed.isEmpty()
						? evenClimb(points, fixed, startOut, endOut, smooth).map(Shaped::fitted).orElse(
							Shaped.failed(FailureKind.TOO_STEEP, tooSteep(points, flatLength(points)), ground))
						: Shaped.failed(FailureKind.OTHER, BRIDGE_HEIGHTS, ground);
				}
				List<CubicBezier3D> segments = segments(withHeights(points, heights), startOut, endOut,
					runStarts(points, fixed), smooth);
				if (firstTry == null) {
					firstTry = segments;
				}
				spline = new RailSpline(segments);
				if (StationGeometry.minRadius(spline, RADIUS_STEP) < MIN_RADIUS) {
					tooSharp = true;
					break;
				}
				if (gradesAreGentle(spline)) {
					return Shaped.fitted(segments);
				}
			}
			if (!tooSharp) {
				Optional<List<CubicBezier3D>> even = evenClimb(points, fixed, startOut, endOut, smooth);
				return even.map(Shaped::fitted)
					.orElse(Shaped.failed(FailureKind.TOO_STEEP, tooSteep(points, spline.length()), firstTry));
			}
			if (!removeSharpest(points, probe, fixed, riverBlocksChords)) {
				return Shaped.failed(FailureKind.CURVE_TOO_TIGHT, CURVE_TOO_TIGHT, firstTry);
			}
		}
		return Shaped.failed(FailureKind.CURVE_TOO_TIGHT, CURVE_TOO_TIGHT, firstTry);
	}

	private static Optional<List<CubicBezier3D>> evenClimb(List<Vec3d> points, Map<Flat, Fixed> fixed,
		CardinalDir startOut, CardinalDir endOut, boolean smooth) {
		if (!fixed.isEmpty() || points.size() < 4) {
			return Optional.empty();
		}
		for (double scale : GRADE_SCALES) {
			double[] heights = evenHeights(points, MAX_GRADE_CHANGE_PER_BLOCK * scale);
			if (heights == null) {
				return Optional.empty();
			}
			List<CubicBezier3D> segments = segments(withHeights(points, heights), startOut, endOut, runStarts(points,
				fixed), smooth);
			RailSpline spline = new RailSpline(segments);
			if (StationGeometry.minRadius(spline, RADIUS_STEP) >= MIN_RADIUS && gradesAreGentle(spline)) {
				return Optional.of(segments);
			}
		}
		return Optional.empty();
	}

	private static double[] evenHeights(List<Vec3d> points, double change) {
		int n = points.size();
		double[] along = new double[n];
		for (int i = 1; i < n; i++) {
			along[i] = along[i - 1] + Math.hypot(points.get(i).x() - points.get(i - 1).x(),
				points.get(i).z() - points.get(i - 1).z());
		}
		double from = points.getFirst().y();
		double rise = points.getLast().y() - from;
		double span = along[n - 2] - along[1];
		double discriminant = span * span - 4 * Math.abs(rise) / change;
		if (discriminant < 0) {
			return null;
		}
		double grade = (span - Math.sqrt(discriminant)) * change / 2;
		if (grade > MAX_GRADE) {
			return null;
		}
		double ramp = grade / change;
		double[] y = new double[n];
		for (int i = 0; i < n; i++) {
			double u = Math.max(0, Math.min(span, along[i] - along[1]));
			y[i] = from + Math.signum(rise) * climbed(u, span, grade, change, ramp);
		}
		return y;
	}

	private static double climbed(double u, double span, double grade, double change, double ramp) {
		if (u < ramp) {
			return change * u * u / 2;
		}
		if (u > span - ramp) {
			double left = span - u;
			return grade * (span - ramp) - change * left * left / 2;
		}
		return change * ramp * ramp / 2 + grade * (u - ramp);
	}

	private static String tooSteep(List<Vec3d> points, double length) {
		double rise = Math.abs(points.getLast().y() - points.getFirst().y());
		return String.format(Locale.ROOT, "too steep: climbs %d blocks in %d blocks of track, needs %d",
			Math.round(rise), Math.round(length), Math.round(trackToClimb(rise)));
	}

	private static double flatLength(List<Vec3d> points) {
		double total = 0;
		for (int i = 1; i < points.size(); i++) {
			total += Math.hypot(points.get(i).x() - points.get(i - 1).x(), points.get(i).z() - points.get(i - 1).z());
		}
		return total;
	}

	private static List<Integer> runStarts(List<Vec3d> points, Map<Flat, Fixed> fixed) {
		List<Integer> result = new ArrayList<>();
		for (int i = 0; i < points.size(); i++) {
			Fixed f = fixed.get(Flat.of(points.get(i)));
			if (f != null && f.runStart()) {
				result.add(i);
			}
		}
		return result;
	}

	private static boolean removeSharpest(List<Vec3d> points, TerrainProbe probe, Map<Flat, Fixed> fixed,
		boolean riverBlocksChords) {
		int worst = -1;
		double worstCos = 1;
		for (int i = 2; i < points.size() - 2; i++) {
			if (fixed.containsKey(Flat.of(points.get(i)))) {
				continue;
			}
			Vec3d in = points.get(i).subtract(points.get(i - 1));
			Vec3d out = points.get(i + 1).subtract(points.get(i));
			double lengths = Math.hypot(in.x(), in.z()) * Math.hypot(out.x(), out.z());
			double cos = lengths == 0 ? -1 : (in.x() * out.x() + in.z() * out.z()) / lengths;
			if (cos < worstCos && chordClear(points.get(i - 1), points.get(i + 1), probe, riverBlocksChords)) {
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

	static double[] heights(List<Vec3d> points, double scale, Map<Flat, Fixed> fixed) {
		int n = points.size();
		double grade = MAX_GRADE * scale;
		double change = MAX_GRADE_CHANGE_PER_BLOCK * scale;
		double[] y = new double[n];
		double[] ground = new double[n];
		boolean[] pinned = new boolean[n];
		Fixed[] runs = new Fixed[n];
		for (int i = 0; i < n; i++) {
			ground[i] = points.get(i).y();
			y[i] = ground[i];
			runs[i] = fixed.get(Flat.of(points.get(i)));
			if (runs[i] != null) {
				pinned[i] = true;
				y[i] = runs[i].flatY();
			}
		}
		y[0] = points.get(0).y();
		y[1] = y[0];
		y[n - 1] = points.get(n - 1).y();
		y[n - 2] = y[n - 1];
		pinned[0] = true;
		pinned[1] = true;
		pinned[n - 2] = true;
		pinned[n - 1] = true;
		double[] d = new double[n - 1];
		double[] along = new double[n];
		for (int i = 0; i < n - 1; i++) {
			d[i] = Math.max(EPSILON, Math.hypot(points.get(i + 1).x() - points.get(i).x(),
				points.get(i + 1).z() - points.get(i).z()));
			along[i + 1] = along[i] + d[i];
		}
		if (!settleRuns(y, runs, pinned, along, grade, change)) {
			return null;
		}
		int[] before = new int[n];
		int[] after = new int[n];
		for (int i = 0; i < n; i++) {
			before[i] = pinned[i] || i == 0 ? i : before[i - 1];
		}
		for (int i = n - 1; i >= 0; i--) {
			after[i] = pinned[i] || i == n - 1 ? i : after[i + 1];
		}
		for (int it = 0; it < HEIGHT_ITERATIONS; it++) {
			for (int i = 2; i < n - 2; i++) {
				if (!pinned[i]) {
					double weight = ground[i] > y[i] ? CUT_WEIGHT : FILL_WEIGHT;
					y[i] += 0.5 * weight * (ground[i] - y[i]);
				}
			}
			clampGrade(y, d, along, before, after, pinned, grade);
			clampChange(y, d, pinned, change);
			clampGrade(y, d, along, before, after, pinned, grade);
		}
		return y;
	}

	private static boolean settleRuns(double[] y, Fixed[] runs, boolean[] pinned, double[] along, double grade,
		double change) {
		boolean[] sloped = new boolean[y.length];
		while (true) {
			int a = -1;
			int b = -1;
			for (int i = 1; i < y.length && b < 0; i++) {
				if (!pinned[i]) {
					continue;
				}
				if (a >= 0 && !reachable(Math.abs(y[i] - y[a]), along[i] - along[a], grade, change)) {
					b = i;
				} else {
					a = i;
				}
			}
			if (b < 0) {
				return true;
			}
			boolean changed = false;
			for (int k : new int[] {a, b}) {
				if (runs[k] != null && !sloped[k]) {
					int partner = runs[k].runStart() ? k + 1 : k - 1;
					y[k] = runs[k].slopeY();
					y[partner] = runs[partner].slopeY();
					sloped[k] = true;
					sloped[partner] = true;
					changed = true;
				}
			}
			if (!changed) {
				return false;
			}
		}
	}

	private static boolean reachable(double rise, double distance, double grade, double change) {
		double ramp = grade / change;
		double limit = distance >= 2 * ramp ? grade * (distance - ramp) : change * distance * distance / 4;
		return rise <= limit + EPSILON;
	}

	private static void clampGrade(double[] y, double[] d, double[] along, int[] before, int[] after,
		boolean[] pinned, double grade) {
		int n = y.length;
		for (int i = 2; i < n - 2; i++) {
			if (pinned[i]) {
				continue;
			}
			int next = after[i];
			double lo = Math.max(y[i - 1] - grade * d[i - 1], y[next] - grade * (along[next] - along[i]));
			double hi = Math.min(y[i - 1] + grade * d[i - 1], y[next] + grade * (along[next] - along[i]));
			y[i] = Math.max(lo, Math.min(hi, y[i]));
		}
		for (int i = n - 3; i >= 2; i--) {
			if (pinned[i]) {
				continue;
			}
			int prev = before[i];
			double lo = Math.max(y[i + 1] - grade * d[i], y[prev] - grade * (along[i] - along[prev]));
			double hi = Math.min(y[i + 1] + grade * d[i], y[prev] + grade * (along[i] - along[prev]));
			y[i] = Math.max(lo, Math.min(hi, y[i]));
		}
	}

	private static void clampChange(double[] y, double[] d, boolean[] pinned, double change) {
		for (int i = 2; i < y.length - 2; i++) {
			if (pinned[i]) {
				continue;
			}
			double before = d[i - 1];
			double after = d[i];
			double straight = (y[i - 1] * after + y[i + 1] * before) / (before + after);
			double slack = change * (before + after) / 2 / (1 / before + 1 / after);
			y[i] = straight + Math.max(-slack, Math.min(slack, y[i] - straight));
		}
	}

	static List<CubicBezier3D> segments(List<Vec3d> p, CardinalDir startOut, CardinalDir endOut,
		List<Integer> runStarts) {
		return segments(p, startOut, endOut, runStarts, false);
	}

	static List<CubicBezier3D> segments(List<Vec3d> p, CardinalDir startOut, CardinalDir endOut,
		List<Integer> runStarts, boolean smooth) {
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
			if (smooth) {
				Vec3d uIn = d[i - 1] > EPSILON ? p.get(i).subtract(p.get(i - 1)).scale(1.0 / d[i - 1]) : Vec3d.ZERO;
				Vec3d uOut = d[i] > EPSILON ? p.get(i + 1).subtract(p.get(i)).scale(1.0 / d[i]) : Vec3d.ZERO;
				Vec3d sum = uIn.add(uOut);
				Vec3d dir = sum.length() > EPSILON ? sum.normalize() : p.get(i + 1).subtract(p.get(i - 1)).normalize();
				in[i] = dir.scale(d[i - 1] / 3);
				out[i] = dir.scale(d[i] / 3);
			} else {
				Vec3d raw = p.get(i + 1).subtract(p.get(i - 1)).scale(0.5);
				double limit = TANGENT_LIMIT * Math.min(d[i - 1], d[i]);
				Vec3d handle = (raw.length() > limit ? raw.normalize().scale(limit) : raw).scale(1.0 / 3);
				in[i] = handle;
				out[i] = handle;
			}
		}
		out[0] = startDir.scale(d[0] / 3);
		in[1] = startDir.scale(d[0] / 3);
		out[1] = startDir.scale(d[1] * LEAD_OUT_HANDLE);
		in[n - 2] = endDir.scale(d[n - 3] * LEAD_OUT_HANDLE);
		out[n - 2] = endDir.scale(d[n - 2] / 3);
		in[n - 1] = endDir.scale(d[n - 2] / 3);
		for (int i : runStarts) {
			Vec3d chord = p.get(i + 1).subtract(p.get(i));
			Vec3d runDir = chord.normalize();
			out[i] = chord.scale(1.0 / 3);
			in[i + 1] = chord.scale(1.0 / 3);
			in[i] = runDir.scale(d[i - 1] * LEAD_OUT_HANDLE);
			out[i + 1] = runDir.scale(d[i + 1] * LEAD_OUT_HANDLE);
		}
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

	private static FitResult measure(List<CubicBezier3D> segments, TerrainProbe probe, List<LockedRun> runs,
		int cantileverMinLength) {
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
		List<BridgeSpan> spans = new ArrayList<>();
		double cantilever = 0;
		for (LockedRun run : runs) {
			double sStart = BridgeRuns.nearestS(spline, run.start(), SPAN_STEP);
			double sEnd = BridgeRuns.nearestS(spline, run.end(), SPAN_STEP);
			BridgeStyle style = sEnd - sStart > cantileverMinLength ? BridgeStyle.CANTILEVER : BridgeStyle.SIMPLE;
			spans.add(new BridgeSpan(sStart, sEnd, run.axis(), run.crossCoord(), style));
			if (style == BridgeStyle.CANTILEVER) {
				cantilever += sEnd - sStart;
			}
		}
		spans.sort(Comparator.comparingDouble(BridgeSpan::sStart));
		return new FitResult(segments, earthwork, bridge, cantilever, List.copyOf(spans));
	}
}
