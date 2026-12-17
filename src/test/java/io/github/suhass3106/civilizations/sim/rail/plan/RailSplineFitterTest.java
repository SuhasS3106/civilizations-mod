package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.Found;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailSplineFitterTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final Vec3d END = new Vec3d(400.5, 64, 0.5);

	private static Optional<FitResult> fitOver(TerrainProbe probe) {
		SearchResult result = RouteSearch.find(probe, START, CardinalDir.EAST, END, CardinalDir.WEST, Set.of(), LIMITS);
		return RailSplineFitter.fit(START, CardinalDir.EAST, END, CardinalDir.WEST, ((Found) result).path(), probe);
	}

	private static RailSpline spline(FitResult fit) {
		return new RailSpline(fit.segments());
	}

	@Test
	void endpointsAreExact() {
		FitResult fit = fitOver(FakeTerrain.flat()).orElseThrow();
		assertEquals(START, fit.segments().get(0).p0());
		assertEquals(END, fit.segments().get(fit.segments().size() - 1).p3());
	}

	@Test
	void leavesTheNodeStraightFor16Blocks() {
		RailSpline spline = spline(fitOver(FakeTerrain.flat()).orElseThrow());
		for (double s = 0; s <= 16; s += 0.5) {
			assertEquals(0.5, spline.sampleAt(s).z(), 0.01);
		}
	}

	@Test
	void gradeNeverPassesTheMaxGrade() {
		FakeTerrain probe = FakeTerrain.withHeight((x, z) -> x >= 120 && x < 280 ? 124 : 64);
		RailSpline spline = spline(fitOver(probe).orElseThrow());
		for (int s = 0; s < spline.length() - 1; s++) {
			Vec3d a = spline.sampleAt(s);
			Vec3d b = spline.sampleAt(s + 1);
			double run = Math.hypot(b.x() - a.x(), b.z() - a.z());
			assertTrue(Math.abs(b.y() - a.y()) <= RailSplineFitter.MAX_GRADE * run + 1e-6);
		}
	}

	@Test
	void radiusIsAtLeast24() {
		List<Waypoint> zigZag = List.of(new Waypoint(24, 8, 64, false), new Waypoint(56, 56, 64, false),
			new Waypoint(88, 8, 64, false), new Waypoint(120, 56, 64, false), new Waypoint(152, 8, 64, false),
			new Waypoint(184, 8, 64, false));
		Optional<FitResult> fit = RailSplineFitter.fit(START, CardinalDir.EAST, new Vec3d(200.5, 64, 0.5),
			CardinalDir.WEST, zigZag, FakeTerrain.flat());
		assertTrue(StationGeometry.minRadius(spline(fit.orElseThrow()), 0.5) >= 24);
	}

	@Test
	void gradeChangesGradually() {
		FakeTerrain probe = FakeTerrain.withHeight((x, z) -> x >= 120 && x < 280 ? 104 : 64);
		RailSpline spline = spline(fitOver(probe).orElseThrow());
		int count = (int) spline.length() - 1;
		double[] grade = new double[count];
		for (int s = 0; s < count; s++) {
			Vec3d a = spline.sampleAt(s);
			Vec3d b = spline.sampleAt(s + 1);
			grade[s] = (b.y() - a.y()) / Math.hypot(b.x() - a.x(), b.z() - a.z());
		}
		for (int s = 0; s + 8 < count; s++) {
			assertTrue(Math.abs(grade[s + 8] - grade[s]) <= 0.02 + 1e-6);
		}
	}

	@Test
	void chordDoesNotCrossOcean() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> (x >> 4) >= 10 && (x >> 4) <= 14 && (z >> 4) >= -1 && (z >> 4) <= 1);
		FitResult fit = fitOver(probe).orElseThrow();
		RailSpline spline = spline(fit);
		for (int s = 0; s <= spline.length(); s++) {
			Vec3d p = spline.sampleAt(s);
			assertFalse(probe.ocean((int) Math.floor(p.x()), (int) Math.floor(p.z())));
		}
	}

	@Test
	void impossibleBendGivesEmpty() {
		Vec3d end = new Vec3d(0.5, 64, 8.5);
		Optional<FitResult> fit = RailSplineFitter.fit(START, CardinalDir.EAST, end, CardinalDir.EAST,
			List.of(new Waypoint(24, 8, 64, false)), FakeTerrain.flat());
		assertTrue(fit.isEmpty());
	}

	@Test
	void impossibleBendSaysTheCurveIsTooTight() {
		Vec3d end = new Vec3d(0.5, 64, 8.5);
		FitOutcome outcome = RailSplineFitter.attempt(START, CardinalDir.EAST, end, CardinalDir.EAST,
			List.of(new Waypoint(24, 8, 64, false)), FakeTerrain.flat(), Set.of(), 16);
		assertEquals(RailSplineFitter.CURVE_TOO_TIGHT, ((FitOutcome.Unfit) outcome).reason());
		assertEquals(FailureKind.CURVE_TOO_TIGHT, ((FitOutcome.Unfit) outcome).kind());
	}

	@Test
	void routeThatMustTurnAQuarterFits() {
		Vec3d end = new Vec3d(200.5, 64, -200.5);
		SearchResult result = RouteSearch.find(FakeTerrain.flat(), START, CardinalDir.EAST, end, CardinalDir.SOUTH,
			Set.of(), LIMITS);
		FitOutcome outcome = RailSplineFitter.attempt(START, CardinalDir.EAST, end, CardinalDir.SOUTH,
			((Found) result).path(), FakeTerrain.flat(), Set.of(), 16);
		assertTrue(outcome instanceof FitOutcome.Fitted, outcome.toString());
	}

	@Test
	void routeThatTurnsBesideAnObstacleFits() {
		Vec3d end = new Vec3d(200.5, 64, -200.5);
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 32 && x < 400 && z > -150 && z < 100);
		SearchResult result = RouteSearch.find(probe, START, CardinalDir.NORTH, end, CardinalDir.WEST, Set.of(),
			LIMITS);
		FitOutcome outcome = RailSplineFitter.attempt(START, CardinalDir.NORTH, end, CardinalDir.WEST,
			((Found) result).path(), probe, Set.of(), 16);
		assertTrue(outcome instanceof FitOutcome.Fitted, outcome.toString());
	}

	@Test
	void failedFitKeepsTheCurveItTried() {
		Vec3d end = new Vec3d(0.5, 64, 8.5);
		FitOutcome outcome = RailSplineFitter.attempt(START, CardinalDir.EAST, end, CardinalDir.EAST,
			List.of(new Waypoint(24, 8, 64, false)), FakeTerrain.flat(), Set.of(), 16);
		List<CubicBezier3D> tried = ((FitOutcome.Unfit) outcome).tried();
		assertEquals(START, tried.getFirst().p0());
		assertEquals(end, tried.getLast().p3());
	}

	@Test
	void shortSteepPathSaysItIsTooSteep() {
		Vec3d end = new Vec3d(120.5, 104, 0.5);
		List<Waypoint> straight = List.of(new Waypoint(24, 0, 64, false), new Waypoint(56, 0, 64, false),
			new Waypoint(88, 0, 64, false), new Waypoint(104, 0, 64, false));
		FitOutcome outcome = RailSplineFitter.attempt(START, CardinalDir.EAST, end, CardinalDir.WEST, straight,
			FakeTerrain.flat(), Set.of(), 16);
		String reason = ((FitOutcome.Unfit) outcome).reason();
		assertTrue(reason.startsWith("too steep: climbs 40 blocks in 120 blocks of track, needs "), reason);
		assertEquals(FailureKind.TOO_STEEP, ((FitOutcome.Unfit) outcome).kind());
	}

	@Test
	void oceanInsideABendSaysTheCurveCrossesOcean() {
		List<Waypoint> corner = List.of(new Waypoint(24, 0, 64, false), new Waypoint(104, 0, 64, false),
			new Waypoint(104, 80, 64, false));
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 70 && x < 103 && z >= 2 && z < 40);
		FitOutcome outcome = RailSplineFitter.attempt(START, CardinalDir.EAST, new Vec3d(104.5, 64, 168.5),
			CardinalDir.NORTH, corner, probe, Set.of(), 16);
		assertEquals(RailSplineFitter.CROSSES_OCEAN, ((FitOutcome.Unfit) outcome).reason());
		assertEquals(FailureKind.OTHER, ((FitOutcome.Unfit) outcome).kind());
	}

	private static FitResult fitTo(Vec3d end, TerrainProbe probe, Set<Long> closedForFit) {
		SearchResult result = RouteSearch.find(probe, START, CardinalDir.EAST, end, CardinalDir.WEST, Set.of(), LIMITS);
		return RailSplineFitter.fit(START, CardinalDir.EAST, end, CardinalDir.WEST, ((Found) result).path(), probe,
			closedForFit, 16).orElseThrow();
	}

	private static FakeTerrain riverAcross(int fromX, int toX) {
		return FakeTerrain.withRiver((x, z) -> x >= fromX && x < toX);
	}

	@Test
	void diagonalRiverCrossingBecomesAnAxisAlignedSpan() {
		FitResult fit = fitTo(new Vec3d(400.5, 64, 120.5), riverAcross(196, 212), Set.of());
		assertEquals(1, fit.bridges().size());
		BridgeSpan span = fit.bridges().get(0);
		assertTrue(span.axis() == CardinalDir.EAST || span.axis() == CardinalDir.WEST);
		RailSpline spline = spline(fit);
		double deckY = spline.sampleAt(span.sStart()).y();
		for (double s = span.sStart(); s <= span.sEnd(); s += 0.5) {
			Vec3d p = spline.sampleAt(s);
			assertEquals(span.crossCoord() + 0.5, p.z(), 1e-6);
			assertEquals(deckY, p.y(), 1e-6);
		}
	}

	@Test
	void narrowRiverGetsASpan() {
		assertEquals(1, fitTo(END, riverAcross(200, 206), Set.of()).bridges().size());
	}

	@Test
	void runInAClosedCellIsDropped() {
		FitResult fit = fitTo(END, riverAcross(200, 206), Set.of(ChunkKey.ofBlock(202, 0).packed()));
		assertTrue(fit.bridges().isEmpty());
	}

	@Test
	void longSpanIsCantilever() {
		FitResult fit = fitTo(END, riverAcross(180, 230), Set.of());
		assertEquals(1, fit.bridges().size());
		BridgeSpan span = fit.bridges().get(0);
		assertEquals(BridgeStyle.CANTILEVER, span.style());
		assertEquals(span.length(), fit.cantileverLength(), 1e-9);
	}

	@Test
	void noRiverGivesNoSpans() {
		FitResult fit = fitTo(END, FakeTerrain.flat(), Set.of());
		assertTrue(fit.bridges().isEmpty());
		assertEquals(0, fit.cantileverLength(), 1e-9);
	}

	private static List<Vec3d> runPoints(Vec3d start, Vec3d runStart, Vec3d runEnd, Vec3d end) {
		List<Vec3d> points = new ArrayList<>();
		points.add(start);
		points.add(new Vec3d(start.x() + 16, 64, start.z()));
		for (double x = start.x() + 32; x < runStart.x() - 48; x += 16) {
			points.add(new Vec3d(x, 64, start.z()));
		}
		points.add(runStart);
		points.add(runEnd);
		for (double x = runEnd.x() + 48; x < end.x() - 24; x += 16) {
			points.add(new Vec3d(x, 64, end.z()));
		}
		points.add(new Vec3d(end.x() - 16, 64, end.z()));
		points.add(end);
		return points;
	}

	private static Map<RailSplineFitter.Flat, RailSplineFitter.Fixed> run(Vec3d runStart, Vec3d runEnd, double flatY,
		double startSlope, double endSlope) {
		Vec3d dir = new Vec3d(1, 0, 0);
		return Map.of(RailSplineFitter.Flat.of(runStart), new RailSplineFitter.Fixed(dir, flatY, startSlope, true),
			RailSplineFitter.Flat.of(runEnd), new RailSplineFitter.Fixed(dir, flatY, endSlope, false));
	}

	private static RailSpline shaped(List<Vec3d> points, Map<RailSplineFitter.Flat, RailSplineFitter.Fixed> fixed) {
		return new RailSpline(RailSplineFitter.shape(points, fixed, CardinalDir.EAST, CardinalDir.WEST,
			FakeTerrain.flat(), true).segments());
	}

	private static double sOf(RailSpline spline, double x) {
		return BridgeRuns.nearestS(spline, new Vec3d(x, 0, 0), 0.25);
	}

	@Test
	void fixedRunIsStraightFlatAndOnTheBlockCentre() {
		Vec3d runStart = new Vec3d(196.5, 64, 8.5);
		Vec3d runEnd = new Vec3d(209.5, 64, 8.5);
		RailSpline spline = shaped(runPoints(START, runStart, runEnd, END), run(runStart, runEnd, 64, 64, 64));
		Vec3d a = spline.segments().stream().filter(c -> c.p0().equals(runStart)).findFirst().orElseThrow().p3();
		assertEquals(runEnd, a);
		for (double x = 197; x <= 209; x += 0.5) {
			Vec3d p = spline.sampleAt(BridgeRuns.nearestS(spline, new Vec3d(x, 0, 8.5), 0.05));
			assertEquals(8.5, p.z(), 1e-6);
			assertEquals(64, p.y(), 1e-6);
		}
	}

	@Test
	void fixedPointsSurviveTolerance8() {
		Vec3d runStart = new Vec3d(196.5, 64, 0.5);
		Vec3d runEnd = new Vec3d(209.5, 64, 0.5);
		List<Vec3d> kept = RailSplineFitter.simplify(runPoints(START, runStart, runEnd, END), 8, FakeTerrain.flat(),
			run(runStart, runEnd, 64, 64, 64), true);
		assertTrue(kept.contains(runStart));
		assertTrue(kept.contains(runEnd));
	}

	@Test
	void slopedRunIsAStraightLine() {
		Vec3d runStart = new Vec3d(100.5, 64, 0.5);
		Vec3d runEnd = new Vec3d(200.5, 68, 0.5);
		List<Vec3d> points = List.of(START, new Vec3d(16.5, 64, 0.5), new Vec3d(48.5, 64, 0.5), runStart, runEnd,
			new Vec3d(248.5, 68, 0.5), new Vec3d(284.5, 68, 0.5), new Vec3d(300.5, 68, 0.5));
		RailSpline spline = new RailSpline(RailSplineFitter.segments(points, CardinalDir.EAST, CardinalDir.WEST,
			List.of(3)));
		double s0 = sOf(spline, 100.5);
		double s1 = sOf(spline, 200.5);
		for (double s = s0 + 1; s < s1 - 1; s += 1) {
			Vec3d a = spline.sampleAt(s);
			Vec3d b = spline.sampleAt(s + 1);
			assertEquals(4.0 / 100, (b.y() - a.y()) / Math.hypot(b.x() - a.x(), b.z() - a.z()), 1e-6);
		}
	}

	@Test
	void infeasibleFlatDeckFallsBackToASlope() {
		Vec3d runStart = new Vec3d(100.5, 64, 0.5);
		Vec3d runEnd = new Vec3d(300.5, 64, 0.5);
		Vec3d end = new Vec3d(436.5, 76, 0.5);
		List<Vec3d> points = runPoints(START, runStart, runEnd, end);
		double[] y = RailSplineFitter.heights(points, 1.0, run(runStart, runEnd, 64, 64, 72));
		assertEquals(72, y[points.indexOf(runEnd)], 1e-9);
		assertEquals(64, y[points.indexOf(runStart)], 1e-9);
	}
}
