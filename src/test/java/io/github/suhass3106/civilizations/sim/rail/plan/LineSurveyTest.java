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
			CardinalDir.WEST, Set.of(), tiny, 16);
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
}
