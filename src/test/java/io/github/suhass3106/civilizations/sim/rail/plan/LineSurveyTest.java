package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LineSurveyTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final FakeTerrain RAMP = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)));

	@Test
	void fittingLineKeepsTheFirstRoute() {
		Vec3d end = new Vec3d(400.5, 64, 0.5);
		SearchResult found = RouteSearch.find(FakeTerrain.flat(), START, CardinalDir.EAST, end, CardinalDir.WEST,
			Set.of(), LIMITS);
		FitOutcome today = RailSplineFitter.attempt(START, CardinalDir.EAST, end, CardinalDir.WEST,
			((SearchResult.Found) found).path(), FakeTerrain.flat(), Set.of(), 16);
		assertEquals(today, LineSurvey.survey(FakeTerrain.flat(), START, CardinalDir.EAST, end, CardinalDir.WEST,
			Set.of(), LIMITS, 16));
	}

	@Test
	void steepPairFailsTodayAndFitsWithADetour() {
		Vec3d end = new Vec3d(200.5, 104, 0.5);
		SearchResult found = RouteSearch.find(RAMP, START, CardinalDir.EAST, end, CardinalDir.WEST, Set.of(), LIMITS);
		FitOutcome today = RailSplineFitter.attempt(START, CardinalDir.EAST, end, CardinalDir.WEST,
			((SearchResult.Found) found).path(), RAMP, Set.of(), 16);
		assertEquals(FailureKind.TOO_STEEP, assertInstanceOf(FitOutcome.Unfit.class, today).kind());
		FitOutcome outcome = LineSurvey.survey(RAMP, START, CardinalDir.EAST, end, CardinalDir.WEST, Set.of(), LIMITS,
			16);
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, outcome).fit();
		assertTrue(fit.length() >= RailSplineFitter.trackToClimb(40), "length " + fit.length());
	}

	@Test
	void detourRankingUsesTheGivenCost() {
		FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(30, x * 30 / 250)));
		Vec3d end = new Vec3d(250.5, 94, 0.5);
		FitResult shortest = ((FitOutcome.Fitted) LineSurvey.survey(ramp, START, CardinalDir.EAST, end,
			CardinalDir.WEST, Set.of(), LIMITS, 16, FitResult::length)).fit();
		FitResult longest = ((FitOutcome.Fitted) LineSurvey.survey(ramp, START, CardinalDir.EAST, end,
			CardinalDir.WEST, Set.of(), LIMITS, 16, fit -> -fit.length())).fit();
		assertTrue(longest.length() > shortest.length(), shortest.length() + " vs " + longest.length());
	}

	@Test
	void explainSaysWhichTryFitted() {
		LineSurvey.Survey flat = LineSurvey.explain(FakeTerrain.flat(), START, CardinalDir.EAST,
			new Vec3d(400.5, 64, 0.5), CardinalDir.WEST, Set.of(), LIMITS, 16, FitResult::length);
		LineSurvey.Survey steep = LineSurvey.explain(RAMP, START, CardinalDir.EAST, new Vec3d(200.5, 104, 0.5),
			CardinalDir.WEST, Set.of(), LIMITS, 16, FitResult::length);
		assertEquals("first try", flat.how());
		assertEquals("arch to one side", steep.how());
		assertInstanceOf(FitOutcome.Fitted.class, steep.outcome());
	}

	@Test
	void steepRampGetsAnArchNoLongerThanTwiceTheNeed() {
		Vec3d end = new Vec3d(200.5, 104, 0.5);
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, LineSurvey.survey(RAMP, START, CardinalDir.EAST,
			end, CardinalDir.WEST, Set.of(), LIMITS, 16)).fit();
		assertTrue(fit.length() <= 2 * RailSplineFitter.trackToClimb(40), "length " + fit.length());
	}

	private static Set<Long> sidesClosed() {
		Set<Long> closed = new java.util.HashSet<>();
		for (int cx = -20; cx <= 34; cx++) {
			for (int cz = 2; cz <= 40; cz++) {
				closed.add(new io.github.suhass3106.civilizations.sim.rail.ChunkKey(cx, cz).packed());
				closed.add(new io.github.suhass3106.civilizations.sim.rail.ChunkKey(cx, -cz - 1).packed());
			}
		}
		return closed;
	}

	@Test
	void archThroughAClosedCellIsNotUsed() {
		Vec3d end = new Vec3d(200.5, 104, 0.5);
		FitOutcome outcome = LineSurvey.survey(RAMP, START, CardinalDir.EAST, end, CardinalDir.WEST, sidesClosed(),
			LIMITS, 16);
		if (outcome instanceof FitOutcome.Fitted fitted) {
			for (io.github.suhass3106.civilizations.sim.rail.CubicBezier3D segment : fitted.fit().segments()) {
				int cz = (int) Math.floor(segment.p0().z()) >> 4;
				assertTrue(cz >= -2 && cz <= 1, "segment start in a closed cell: " + segment.p0());
			}
		}
	}

	@Test
	void impossibleClimbFailsWithTheNeededLength() {
		SearchLimits shortLimits = new SearchLimits(200000, 300);
		FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(80, x / 2)));
		FitOutcome outcome = LineSurvey.survey(ramp, START, CardinalDir.EAST, new Vec3d(160.5, 144, 0.5),
			CardinalDir.WEST, Set.of(), shortLimits, 16);
		FitOutcome.Unfit unfit = assertInstanceOf(FitOutcome.Unfit.class, outcome);
		assertEquals(FailureKind.TOO_STEEP, unfit.kind());
		assertTrue(unfit.reason().contains("needs"), unfit.reason());
	}

	@Test
	void candidatesInOceanAreSkipped() {
		FakeTerrain ramp = new FakeTerrain((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)), (x, z) -> z > 40,
			(x, z) -> false);
		FitOutcome outcome = LineSurvey.survey(ramp, START, CardinalDir.EAST, new Vec3d(200.5, 104, 0.5),
			CardinalDir.WEST, Set.of(), LIMITS, 16);
		assertInstanceOf(FitOutcome.Fitted.class, outcome);
	}

	@Test
	void budgetExhaustionKeepsTheSteepReason() {
		SearchLimits tiny = new SearchLimits(400, 4096);
		FitOutcome outcome = LineSurvey.survey(RAMP, START, CardinalDir.EAST, new Vec3d(200.5, 104, 0.5),
			CardinalDir.WEST, sidesClosed(), tiny, 16);
		FitOutcome.Unfit unfit = assertInstanceOf(FitOutcome.Unfit.class, outcome);
		assertEquals(FailureKind.TOO_STEEP, unfit.kind());
	}

	@Test
	void candidatesAreEighteenInSpecOrder() {
		List<int[]> via = LineSurvey.candidates(new Vec3d(0, 64, 0), new Vec3d(200, 64, 0), 300);
		assertEquals(18, via.size());
		assertEquals(100, via.get(0)[0]);
		assertTrue(via.get(0)[1] < 0 && via.get(1)[1] > 0);
		assertEquals(Math.round(Math.sqrt(150.0 * 150 - 100 * 100)), Math.abs(via.get(0)[1]), 1);
	}

	@Test
	void stationsThatFaceTheSameWayFitWithALongerRunOut() {
		Vec3d end = new Vec3d(40.5, 64, -119.5);
		SearchResult found = RouteSearch.find(FakeTerrain.flat(), START, CardinalDir.NORTH, end, CardinalDir.NORTH,
			Set.of(), LIMITS);
		FitOutcome today = RailSplineFitter.attempt(START, CardinalDir.NORTH, end, CardinalDir.NORTH,
			((SearchResult.Found) found).path(), FakeTerrain.flat(), Set.of(), 16);
		assertEquals(FailureKind.CURVE_TOO_TIGHT, assertInstanceOf(FitOutcome.Unfit.class, today).kind());
		assertInstanceOf(FitOutcome.Fitted.class, LineSurvey.survey(FakeTerrain.flat(), START, CardinalDir.NORTH, end,
			CardinalDir.NORTH, Set.of(), LIMITS, 16));
	}

	@Test
	void climbOf24BlocksUsesAShortArch() {
		FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(24, x * 24 / 120)));
		Vec3d end = new Vec3d(120.5, 88, 0.5);
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, LineSurvey.survey(ramp, START, CardinalDir.EAST,
			end, CardinalDir.WEST, Set.of(), LIMITS, 16, FitResult::length)).fit();
		assertTrue(fit.length() <= 2 * RailSplineFitter.trackToClimb(24), "length " + fit.length());
	}

	@Test
	void twoNorthFacingStations100ApartFitOnFlatGround() {
		Vec3d end = new Vec3d(100.5, 64, 0.5);
		FitOutcome outcome = LineSurvey.survey(FakeTerrain.flat(), START, CardinalDir.NORTH, end, CardinalDir.NORTH,
			Set.of(), LIMITS, 16);
		assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString());
	}

	@Test
	void twoEastFacingStations80ApartOnEachAxisFitOnFlatGround() {
		Vec3d end = new Vec3d(80.5, 64, 80.5);
		FitOutcome outcome = LineSurvey.survey(FakeTerrain.flat(), START, CardinalDir.EAST, end, CardinalDir.EAST,
			Set.of(), LIMITS, 16);
		assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString());
	}
}
