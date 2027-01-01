package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.LockedRun;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.Stretch;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackLine.Knot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class RailSplineFitter {
	public static final double MAX_GRADE = 0.15;
	public static final double MAX_GRADE_CHANGE_PER_BLOCK = 0.0025;
	public static final double LEAD_OUT = 16;
	public static final String CURVE_TOO_TIGHT = "curve too tight";
	public static final String CROSSES_OCEAN = "curve crosses ocean";
	public static final String NO_LEVEL_BRIDGE = "no place for a straight and level bridge";
	public static final String NO_WAY_ACROSS_A_LINE = "no safe way across a different line";

	private static final double[] WIDENINGS = {2, 1};
	private static final double[] GRADE_SCALES = {1.0, 0.85, 0.7, 0.55, 0.4};
	private static final double OCEAN_STEP = 2;
	private static final int GRADE_CHANGE_WINDOW = 8;
	private static final double EPSILON = 1e-6;
	private static final int BRIDGE_ROUNDS = 4;
	private static final double KNOT_STEP = 16;
	private static final double KNOT_TURN = Math.PI / 8;
	private static final double CLOSEST_KNOTS = 6;
	private static final double SPAN_STEP = 0.25;

	private static final double GRADE_INTO_A_VALLEY = 0.08;
	private static final double SPARE_BANK = 4;
	private static final double VALLEY_STEP = 4;
	private static final List<Banks> BANKS = List.of(new Banks(RailColumns.BANK_HEIGHT, false),
		new Banks(RailColumns.HIGHEST_BANK, false), new Banks(RailColumns.HIGHEST_BANK, true));

	private record Banks(int highest, boolean fillEachDryValley) {
	}

	private RailSplineFitter() {
	}

	public static FitOutcome attempt(LineBrief brief, List<Waypoint> path, ToDoubleFunction<FitResult> cost) {
		FitOutcome.Unfit first = null;
		List<Vec3d> withoutABridge = List.of();
		for (Banks banks : BANKS) {
			for (double widening : WIDENINGS) {
				for (TrackPlan plan : TrackLegs.through(brief, path, widening)) {
					FitOutcome outcome = cheapest(brief, plan, banks, cost);
					if (outcome instanceof FitOutcome.Fitted) {
						return outcome;
					}
					if (outcome instanceof FitOutcome.Unfit unfit) {
						first = first == null ? unfit : first;
						withoutABridge = unfit.withoutABridge().isEmpty() ? withoutABridge : unfit.withoutABridge();
					}
				}
			}
		}
		return first == null ? new FitOutcome.Unfit(FailureKind.CURVE_TOO_TIGHT, CURVE_TOO_TIGHT, List.of())
			: first.failingAt(withoutABridge);
	}

	static Optional<FitResult> along(LineBrief brief, TrackPlan plan, ToDoubleFunction<FitResult> cost) {
		return BANKS.stream().flatMap(banks -> cheapest(brief, plan, banks, cost).fitIfAny().stream()).findFirst();
	}

	public static double trackToClimb(double rise) {
		return rise / MAX_GRADE + MAX_GRADE / MAX_GRADE_CHANGE_PER_BLOCK + 2 * LEAD_OUT;
	}

	private static FitOutcome cheapest(LineBrief brief, TrackPlan plan, Banks banks, ToDoubleFunction<FitResult> cost) {
		List<FitOutcome> outcomes = CrossingRuns.choices(plan, brief).stream()
			.map(crossings -> fit(brief, plan, banks, crossings)).toList();
		return outcomes.stream().flatMap(outcome -> outcome instanceof FitOutcome.Fitted fitted ? Stream.of(fitted) : Stream.empty())
			.min(Comparator.comparingDouble(fitted -> cost.applyAsDouble(fitted.fit()))).map(FitOutcome.class::cast)
			.or(() -> outcomes.stream().findFirst()).orElseGet(() -> noWayAcross(plan, brief));
	}

	private static FitOutcome noWayAcross(TrackPlan plan, LineBrief brief) {
		return new FitOutcome.Unfit(FailureKind.CROSSES_LINE, NO_WAY_ACROSS_A_LINE,
			TrackLine.of(plan, knots(plan, List.of(), brief)).segments());
	}

	private static FitOutcome fit(LineBrief brief, TrackPlan plan, Banks banks, List<LockedRun> crossings) {
		List<LockedRun> runs = BridgeRuns.joined(crossings);
		if (!BridgeRuns.areApart(runs)) {
			return noWayAcross(plan, brief);
		}
		List<Valley> valleys = banks.fillEachDryValley ? valleys(plan, brief) : List.of();
		Optional<TrackLine> line = climb(plan, runs, brief, valleys);
		if (line.isEmpty() && !crossings.isEmpty()) {
			return noWayAcross(plan, brief);
		}
		if (line.isEmpty()) {
			return new FitOutcome.Unfit(FailureKind.TOO_STEEP, tooSteep(brief, plan.length()),
				TrackLine.of(plan, knots(plan, runs, brief)).segments());
		}
		List<Vec3d> withoutABridge = new ArrayList<>();
		for (int round = 0; round < BRIDGE_ROUNDS && line.isPresent(); round++) {
			List<LockedRun> known = runs;
			TrackLine now = line.get();
			List<Stretch> open = BridgeRuns.stretches(now, brief, banks.highest).stream()
				.filter(stretch -> known.stream().noneMatch(run -> run.covers(stretch))).toList();
			if (open.isEmpty()) {
				return checked(now, runs, brief);
			}
			List<LockedRun> found = new ArrayList<>();
			for (Stretch stretch : open) {
				BridgeRuns.align(stretch, now, brief, banks.highest).ifPresentOrElse(found::add,
					() -> withoutABridge.addAll(placesOn(now, stretch)));
			}
			if (found.size() < open.size()) {
				break;
			}
			runs = BridgeRuns.joined(Stream.concat(known.stream(), found.stream()).toList());
			line = BridgeRuns.areApart(runs) ? climb(plan, runs, brief, valleys) : Optional.empty();
		}
		return new FitOutcome.Unfit(FailureKind.NO_BRIDGE, NO_LEVEL_BRIDGE, line.map(TrackLine::segments).orElse(List.of()),
			withoutABridge);
	}

	private static List<Vec3d> placesOn(TrackLine line, Stretch stretch) {
		return DoubleStream.iterate(stretch.startS(), s -> s <= stretch.endS(), s -> s + VALLEY_STEP).mapToObj(line::at)
			.toList();
	}

	private static FitOutcome checked(TrackLine line, List<LockedRun> runs, LineBrief brief) {
		RailSpline spline = new RailSpline(line.segments());
		if (crossesOcean(spline, brief.probe())) {
			return new FitOutcome.Unfit(FailureKind.OTHER, CROSSES_OCEAN, line.segments());
		}
		if (!RoadCrossings.allAllowed(spline, brief.probe())) {
			return new FitOutcome.Unfit(FailureKind.CROSSES_ROAD, RoadCrossings.BAD_HEIGHT, line.segments());
		}
		if (!brief.lines().areCrossedSafely(spline, brief.tracksToTheRight())) {
			return new FitOutcome.Unfit(FailureKind.CROSSES_LINE, NO_WAY_ACROSS_A_LINE, line.segments());
		}
		return new FitOutcome.Fitted(measure(line.segments(), runs, brief));
	}

	private record Valley(double s, double highestTrack) {
	}

	private static List<Valley> valleys(TrackPlan plan, LineBrief brief) {
		return DoubleStream.iterate(LEAD_OUT, s -> s <= plan.length() - LEAD_OUT, s -> s + VALLEY_STEP).boxed()
			.flatMap(s -> {
				TrackPlan.Piece piece = plan.pieceAt(s);
				Vec3d first = piece.at(s);
				Vec3d right = TrackPlan.direction(piece.headingAt(s)).cross(Vec3d.UP);
				return brief.tracksToTheRight().stream().map(across -> first.add(right.scale(across)))
					.filter(at -> !brief.probe().river((int) Math.floor(at.x()), (int) Math.floor(at.z())))
					.map(at -> new Valley(s, brief.probe().groundY((int) Math.floor(at.x()), (int) Math.floor(at.z()))
						+ RailColumns.HIGHEST_BANK - SPARE_BANK));
			}).toList();
	}

	private static List<Knot> below(List<Knot> knots, List<Valley> valleys) {
		return knots.stream().map(knot -> knot.isLevel() ? knot : knot.atHeight(Math.min(knot.at().y(), valleys.stream()
			.mapToDouble(valley -> valley.highestTrack + GRADE_INTO_A_VALLEY * Math.abs(valley.s - knot.s()))
			.min().orElse(Double.POSITIVE_INFINITY)))).toList();
	}

	private static Optional<TrackLine> climb(TrackPlan plan, List<LockedRun> runs, LineBrief brief, List<Valley> valleys) {
		List<Knot> knots = below(knots(plan, runs, brief), valleys);
		Stream<Optional<double[]>> nearTheGround = DoubleStream.of(GRADE_SCALES).boxed()
			.map(scale -> TrackHeights.nearTheGround(knots, runs, scale));
		Stream<Optional<double[]>> evenly = DoubleStream.of(GRADE_SCALES).boxed()
			.map(scale -> TrackHeights.evenly(knots, runs, scale));
		return Stream.concat(nearTheGround, evenly).flatMap(Optional::stream).map(heights -> atHeights(plan, knots, heights))
			.filter(line -> gradesAreGentle(new RailSpline(line.segments()))).findFirst();
	}

	private static TrackLine atHeights(TrackPlan plan, List<Knot> knots, double[] heights) {
		List<Knot> lifted = new ArrayList<>();
		for (int i = 0; i < heights.length; i++) {
			lifted.add(knots.get(i).atHeight(heights[i]));
		}
		return TrackLine.of(plan, lifted);
	}

	private static List<Knot> knots(TrackPlan plan, List<LockedRun> runs, LineBrief brief) {
		double length = plan.length();
		TreeMap<Double, Knot> knots = new TreeMap<>();
		Vec3d start = brief.from().position();
		Vec3d end = brief.to().position();
		level(knots, plan, 0, start);
		level(knots, plan, LEAD_OUT, start.add(brief.from().outward().vector().scale(LEAD_OUT)));
		level(knots, plan, length - LEAD_OUT, end.add(brief.to().outward().vector().scale(LEAD_OUT)));
		level(knots, plan, length, end);
		for (LockedRun run : runs) {
			level(knots, plan, run.startS(), run.start());
			level(knots, plan, run.endS(), run.end());
		}
		for (TrackPlan.Piece piece : plan.pieces()) {
			free(knots, plan, runs, piece.startS(), EPSILON, brief.probe());
		}
		for (TrackPlan.Piece piece : plan.pieces()) {
			int parts = (int) Math.ceil(Math.max(piece.length() / KNOT_STEP, Math.abs(piece.turn()) / KNOT_TURN));
			for (int part = 1; part < parts; part++) {
				free(knots, plan, runs, piece.startS() + piece.length() * part / parts, CLOSEST_KNOTS, brief.probe());
			}
		}
		return List.copyOf(knots.values());
	}

	private static void level(TreeMap<Double, Knot> knots, TrackPlan plan, double s, Vec3d at) {
		knots.put(s, new Knot(s, at, plan.pieceAt(s).headingAt(s), true));
	}

	private static void free(TreeMap<Double, Knot> knots, TrackPlan plan, List<LockedRun> runs, double s, double room,
		TerrainProbe probe) {
		if (s < LEAD_OUT || s > plan.length() - LEAD_OUT || runs.stream().anyMatch(run -> run.startS() <= s && s <= run.endS())
			|| s - knots.floorKey(s) < room || knots.ceilingKey(s) - s < room) {
			return;
		}
		TrackPlan.Piece piece = plan.pieceAt(s);
		Vec3d at = piece.at(s);
		int ground = probe.groundY((int) Math.floor(at.x()), (int) Math.floor(at.z()));
		knots.put(s, new Knot(s, new Vec3d(at.x(), ground, at.z()), piece.headingAt(s), false));
	}

	private static String tooSteep(LineBrief brief, double length) {
		return String.format(Locale.ROOT, "too steep: climbs %d blocks in %d blocks of track, needs %d",
			Math.round(brief.climb()), Math.round(length), Math.round(trackToClimb(brief.climb())));
	}

	private static boolean gradesAreGentle(RailSpline spline) {
		int count = (int) Math.floor(spline.length());
		double[] grade = new double[count];
		for (int k = 0; k < count; k++) {
			Vec3d a = spline.sampleAt(k);
			Vec3d b = spline.sampleAt(k + 1);
			double run = a.horizontalDistance(b);
			grade[k] = run < EPSILON ? 0 : (b.y() - a.y()) / run;
			if (Math.abs(grade[k]) > MAX_GRADE + EPSILON) {
				return false;
			}
		}
		double allowed = MAX_GRADE_CHANGE_PER_BLOCK * GRADE_CHANGE_WINDOW + EPSILON;
		for (int k = 0; k + GRADE_CHANGE_WINDOW < count; k++) {
			if (Math.abs(grade[k + GRADE_CHANGE_WINDOW] - grade[k]) > allowed) {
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

	private static FitResult measure(List<CubicBezier3D> segments, List<LockedRun> runs, LineBrief brief) {
		RailSpline spline = new RailSpline(segments);
		List<BridgeSpan> spans = runs.stream().filter(LockedRun::isBridge).map(run -> span(run, spline, brief))
			.sorted(Comparator.comparingDouble(BridgeSpan::sStart)).toList();
		List<TrackWork> work = IntStream.range(RailEdge.FIRST_TRACK, brief.tracks())
			.mapToObj(track -> TrackWork.of(spline, track, brief.side(), spans, brief.probe())).toList();
		return new FitResult(segments, work, spans);
	}

	private static BridgeSpan span(LockedRun run, RailSpline spline, LineBrief brief) {
		double sStart = BridgeRuns.nearestS(spline, run.start(), SPAN_STEP);
		double sEnd = BridgeRuns.nearestS(spline, run.end(), SPAN_STEP);
		return new BridgeSpan(sStart, sEnd, run.axis(), run.crossCoord(),
			sEnd - sStart > brief.cantileverMinLength() ? BridgeStyle.CANTILEVER : BridgeStyle.SIMPLE);
	}
}
