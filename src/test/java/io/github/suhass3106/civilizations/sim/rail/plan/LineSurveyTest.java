package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LineSurveyTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final double LONGEST_DETOUR = 2.75;
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final FakeTerrain RAMP = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)));
	private static final Vec3d TOP_OF_THE_RAMP = new Vec3d(200.5, 104, 0.5);

	private static LineBrief brief(TerrainProbe probe, CardinalDir startOut, Vec3d end, CardinalDir endOut,
		Set<Long> closed) {
		return Briefs.single(START, startOut, end, endOut, probe, closed);
	}

	private static LineBrief eastTo(Vec3d end, TerrainProbe probe) {
		return Briefs.eastward(START, end, probe);
	}

	private static FitOutcome survey(LineBrief brief) {
		return LineSurvey.survey(brief, LIMITS, Briefs::work);
	}

	private static FitOutcome firstTry(LineBrief brief) {
		SearchResult found = RouteSearch.find(brief, LIMITS);
		return RailSplineFitter.attempt(brief, ((SearchResult.Found) found).path(), Briefs::work);
	}

	@Test
	void aLineOnFlatGroundIsAsShortAsPossible() {
		LineBrief brief = eastTo(new Vec3d(400.5, 64, 0.5), FakeTerrain.flat());
		assertEquals(400, survey(brief).fitIfAny().orElseThrow().length(), 0.5);
	}

	@Test
	void steepPairFailsTodayAndFitsWithADetour() {
		LineBrief brief = eastTo(TOP_OF_THE_RAMP, RAMP);
		assertEquals(FailureKind.TOO_STEEP, assertInstanceOf(FitOutcome.Unfit.class, firstTry(brief)).kind());
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, survey(brief)).fit();
		assertTrue(fit.length() >= RailSplineFitter.trackToClimb(40), "length " + fit.length());
	}

	@Test
	void detourRankingUsesTheGivenCost() {
		LineBrief brief = eastTo(new Vec3d(250.5, 94, 0.5),
			FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(30, x * 30 / 250))));
		FitResult shortest = ((FitOutcome.Fitted) LineSurvey.survey(brief, LIMITS, FitResult::length)).fit();
		FitResult longest = ((FitOutcome.Fitted) LineSurvey.survey(brief, LIMITS, fit -> -fit.length())).fit();
		assertTrue(longest.length() > shortest.length(), shortest.length() + " vs " + longest.length());
	}

	@Test
	void explainSaysWhichTryFitted() {
		LineSurvey.Survey flat = LineSurvey.explain(eastTo(new Vec3d(400.5, 64, 0.5), FakeTerrain.flat()), LIMITS,
			FitResult::length);
		LineSurvey.Survey steep = LineSurvey.explain(eastTo(TOP_OF_THE_RAMP, RAMP), LIMITS, FitResult::length);
		assertTrue(flat.how().startsWith("straight for "), flat.how());
		assertEquals("detour, because of: TOO_STEEP", steep.how());
		assertInstanceOf(FitOutcome.Fitted.class, steep.outcome());
	}

	@Test
	void steepRampGetsADetourOfALimitedLength() {
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, survey(eastTo(TOP_OF_THE_RAMP, RAMP))).fit();
		assertTrue(fit.length() <= LONGEST_DETOUR *RailSplineFitter.trackToClimb(40), "length " + fit.length());
	}

	private static LineBrief betweenClosedSides() {
		Set<Long> closed = new HashSet<>();
		for (int cx = -20; cx <= 34; cx++) {
			for (int cz = 2; cz <= 40; cz++) {
				closed.add(new ChunkKey(cx, cz).packed());
				closed.add(new ChunkKey(cx, -cz - 1).packed());
			}
		}
		return brief(RAMP, CardinalDir.EAST, TOP_OF_THE_RAMP, CardinalDir.WEST, closed);
	}

	@Test
	void aDetourThroughAClosedCellIsNotUsed() {
		if (survey(betweenClosedSides()) instanceof FitOutcome.Fitted fitted) {
			for (CubicBezier3D segment : fitted.fit().segments()) {
				int cz = (int) Math.floor(segment.p0().z()) >> 4;
				assertTrue(cz >= -2 && cz <= 1, "segment start in a closed cell: " + segment.p0());
			}
		}
	}

	@Test
	void impossibleClimbFailsWithTheNeededLength() {
		LineBrief brief = eastTo(new Vec3d(160.5, 144, 0.5),
			FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(80, x / 2))));
		FitOutcome outcome = LineSurvey.survey(brief, new SearchLimits(200000, 300), Briefs::work);
		FitOutcome.Unfit unfit = assertInstanceOf(FitOutcome.Unfit.class, outcome);
		assertEquals(FailureKind.TOO_STEEP, unfit.kind());
		assertTrue(unfit.reason().contains("needs"), unfit.reason());
	}

	@Test
	void candidatesInOceanAreSkipped() {
		FakeTerrain ramp = new FakeTerrain((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)), (x, z) -> z > 40,
			(x, z) -> false);
		assertInstanceOf(FitOutcome.Fitted.class, survey(eastTo(TOP_OF_THE_RAMP, ramp)));
	}

	@Test
	void budgetExhaustionKeepsTheSteepReason() {
		FitOutcome outcome = LineSurvey.survey(betweenClosedSides(), new SearchLimits(400, 4096), Briefs::work);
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
		LineBrief brief = brief(FakeTerrain.flat(), CardinalDir.NORTH, new Vec3d(40.5, 64, -119.5), CardinalDir.NORTH,
			Set.of());
		assertEquals(FailureKind.CURVE_TOO_TIGHT, assertInstanceOf(FitOutcome.Unfit.class, firstTry(brief)).kind());
		assertInstanceOf(FitOutcome.Fitted.class, survey(brief));
	}

	@Test
	void climbOf24BlocksUsesAShortDetour() {
		LineBrief brief = eastTo(new Vec3d(120.5, 88, 0.5),
			FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(24, x * 24 / 120))));
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class,
			LineSurvey.survey(brief, LIMITS, FitResult::length)).fit();
		assertTrue(fit.length() <= LONGEST_DETOUR * RailSplineFitter.trackToClimb(24), "length " + fit.length());
	}

	@Test
	void twoNorthFacingStations100ApartFitOnFlatGround() {
		FitOutcome outcome = survey(brief(FakeTerrain.flat(), CardinalDir.NORTH, new Vec3d(100.5, 64, 0.5),
			CardinalDir.NORTH, Set.of()));
		assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString());
	}

	@Test
	void twoEastFacingStations80ApartOnEachAxisFitOnFlatGround() {
		FitOutcome outcome = survey(brief(FakeTerrain.flat(), CardinalDir.EAST, new Vec3d(80.5, 64, 80.5),
			CardinalDir.EAST, Set.of()));
		assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString());
	}
}
