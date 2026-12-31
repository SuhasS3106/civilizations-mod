package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailSplineFitterTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final Vec3d END = new Vec3d(400.5, 64, 0.5);
	private static final Vec3d TOO_NEAR = new Vec3d(0.5, 64, 8.5);

	private static FitOutcome attempt(CardinalDir startOut, Vec3d end, CardinalDir endOut, List<Waypoint> path,
		TerrainProbe probe) {
		return RailSplineFitter.attempt(Briefs.single(START, startOut, end, endOut, probe, Set.of()), path,
			Briefs::work);
	}

	private static FitOutcome attemptOnTheRoute(LineBrief brief) {
		return RailSplineFitter.attempt(brief, ((Found) RouteSearch.find(brief, LIMITS)).path(), Briefs::work);
	}

	private static Optional<FitResult> fitOver(TerrainProbe probe) {
		return attemptOnTheRoute(Briefs.eastward(START, END, probe)).fitIfAny();
	}

	private static FitResult fitTo(Vec3d end, TerrainProbe probe) {
		return LineSurvey.survey(Briefs.eastward(START, end, probe), LIMITS, Briefs::work).fitIfAny().orElseThrow();
	}

	private static RailSpline spline(FitResult fit) {
		return new RailSpline(fit.segments());
	}

	private static FitOutcome.Unfit unfit(FitOutcome outcome) {
		return assertInstanceOf(FitOutcome.Unfit.class, outcome);
	}

	@Test
	void endpointsAreExact() {
		FitResult fit = fitOver(FakeTerrain.flat()).orElseThrow();
		assertEquals(START, fit.segments().getFirst().p0());
		assertEquals(END, fit.segments().getLast().p3());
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
			assertTrue(Math.abs(b.y() - a.y()) <= RailSplineFitter.MAX_GRADE * a.horizontalDistance(b) + 1e-6);
		}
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
			grade[s] = (b.y() - a.y()) / a.horizontalDistance(b);
		}
		for (int s = 0; s + 8 < count; s++) {
			assertTrue(Math.abs(grade[s + 8] - grade[s]) <= 0.02 + 1e-6);
		}
	}

	@Test
	void chordDoesNotCrossOcean() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> (x >> 4) >= 10 && (x >> 4) <= 14 && (z >> 4) >= -1 && (z >> 4) <= 1);
		RailSpline spline = spline(fitOver(probe).orElseThrow());
		for (int s = 0; s <= spline.length(); s++) {
			Vec3d p = spline.sampleAt(s);
			assertFalse(probe.ocean((int) Math.floor(p.x()), (int) Math.floor(p.z())));
		}
	}

	@Test
	void impossibleBendSaysTheCurveIsTooTight() {
		FitOutcome.Unfit unfit = unfit(attempt(CardinalDir.EAST, TOO_NEAR, CardinalDir.EAST,
			List.of(new Waypoint(24, 8, 64, false)), FakeTerrain.flat()));
		assertEquals(RailSplineFitter.CURVE_TOO_TIGHT, unfit.reason());
		assertEquals(FailureKind.CURVE_TOO_TIGHT, unfit.kind());
	}

	@Test
	void routeThatMustTurnAQuarterFitsWithARadiusOfAtLeast24() {
		FitOutcome outcome = attemptOnTheRoute(Briefs.single(START, CardinalDir.EAST, new Vec3d(200.5, 64, -200.5),
			CardinalDir.SOUTH, FakeTerrain.flat(), Set.of()));
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString()).fit();
		assertTrue(StationGeometry.minRadius(spline(fit), 0.5) >= 24);
	}

	@Test
	void routeThatTurnsBesideAnObstacleFits() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 32 && x < 400 && z > -150 && z < 100);
		FitOutcome outcome = attemptOnTheRoute(Briefs.single(START, CardinalDir.NORTH, new Vec3d(200.5, 64, -200.5),
			CardinalDir.WEST, probe, Set.of()));
		assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString());
	}

	private static FitOutcome.Unfit shortSteepLine(Vec3d end) {
		List<Waypoint> straight = List.of(new Waypoint(24, 0, 64, false), new Waypoint(56, 0, 64, false),
			new Waypoint(88, 0, 64, false), new Waypoint(104, 0, 64, false));
		return unfit(attempt(CardinalDir.EAST, end, CardinalDir.WEST, straight, FakeTerrain.flat()));
	}

	@Test
	void failedFitKeepsTheCurveItTried() {
		Vec3d end = new Vec3d(120.5, 104, 0.5);
		List<CubicBezier3D> tried = shortSteepLine(end).tried();
		assertEquals(START, tried.getFirst().p0());
		assertEquals(end, tried.getLast().p3());
	}

	@Test
	void shortSteepPathSaysItIsTooSteep() {
		FitOutcome.Unfit unfit = shortSteepLine(new Vec3d(120.5, 104, 0.5));
		assertTrue(unfit.reason().startsWith("too steep: climbs 40 blocks in 120 blocks of track, needs "), unfit.reason());
		assertEquals(FailureKind.TOO_STEEP, unfit.kind());
	}

	@Test
	void oceanInsideABendSaysTheCurveCrossesOcean() {
		List<Waypoint> corner = List.of(new Waypoint(24, 0, 64, false), new Waypoint(104, 0, 64, false),
			new Waypoint(104, 80, 64, false));
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 70 && x < 103 && z >= 2 && z < 40);
		FitOutcome.Unfit unfit = unfit(attempt(CardinalDir.EAST, new Vec3d(104.5, 64, 168.5), CardinalDir.NORTH, corner, probe));
		assertEquals(RailSplineFitter.CROSSES_OCEAN, unfit.reason());
		assertEquals(FailureKind.OTHER, unfit.kind());
	}

	private static FakeTerrain riverAcross(int fromX, int toX) {
		return FakeTerrain.withRiver((x, z) -> x >= fromX && x < toX);
	}

	@Test
	void riverBetweenStationsOnOtherLinesGetsAStraightLevelSpan() {
		FitResult fit = fitTo(new Vec3d(400.5, 64, 120.5), riverAcross(196, 212));
		assertEquals(1, fit.bridges().size());
		BridgeSpan span = fit.bridges().getFirst();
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
		assertEquals(1, fitTo(END, riverAcross(200, 206)).bridges().size());
	}

	@Test
	void aRiverWithoutAPlaceForALevelBridgeIsRefused() {
		SearchResult route = RouteSearch.find(Briefs.eastward(START, END, riverAcross(200, 206)), LIMITS);
		LineBrief closedAtTheRiver = Briefs.single(START, CardinalDir.EAST, END, CardinalDir.WEST, riverAcross(200, 206),
			Set.of(ChunkKey.ofBlock(202, 0).packed()));
		FitOutcome.Unfit unfit = unfit(RailSplineFitter.attempt(closedAtTheRiver, ((Found) route).path(), Briefs::work));
		assertEquals(FailureKind.NO_BRIDGE, unfit.kind());
		assertEquals(RailSplineFitter.NO_LEVEL_BRIDGE, unfit.reason());
	}

	@Test
	void longSpanIsCantilever() {
		FitResult fit = fitTo(END, riverAcross(180, 230));
		assertEquals(1, fit.bridges().size());
		BridgeSpan span = fit.bridges().getFirst();
		assertEquals(BridgeStyle.CANTILEVER, span.style());
		assertEquals(span.length(), fit.total().cantileverLength(), 1e-9);
	}

	@Test
	void noRiverGivesNoSpans() {
		FitResult fit = fitTo(END, FakeTerrain.flat());
		assertTrue(fit.bridges().isEmpty());
		assertEquals(0, fit.total().cantileverLength(), 1e-9);
	}

	@Test
	void aDeckThatIsTooLowGoesUpAndStaysLevel() {
		FitResult fit = fitTo(new Vec3d(400.5, 69, 0.5), riverAcross(100, 300));
		BridgeSpan span = fit.bridges().getFirst();
		RailSpline spline = spline(fit);
		assertTrue(spline.sampleAt(span.sStart()).y() > 64, "deck at " + spline.sampleAt(span.sStart()));
		assertEquals(spline.sampleAt(span.sStart()).y(), spline.sampleAt(span.sEnd()).y(), 1e-3);
	}

	@Test
	void aDeckThatCannotMeetTheTwoEndsIsRefused() {
		FitOutcome outcome = attemptOnTheRoute(Briefs.eastward(START, new Vec3d(400.5, 80, 0.5), riverAcross(100, 300)));
		assertEquals(FailureKind.NO_BRIDGE, unfit(outcome).kind());
	}
}
