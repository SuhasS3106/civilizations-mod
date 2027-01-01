package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class TrackClimbTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final int TOP = 124;
	private static final int VALLEY = 64;
	private static final Vec3d ON_THE_MOUNTAIN = new Vec3d(0.5, TOP, 0.5);
	private static final Vec3d IN_THE_VALLEY = new Vec3d(600.5, VALLEY, 0.5);

	private static TerrainProbe mountain(int slopeStart, double slope) {
		return FakeTerrain.withHeight((x, z) -> (int) Math.clamp(TOP - slope * (x - slopeStart), VALLEY, TOP));
	}

	@Test
	void aTrackGoesDownASteepSlopeOnALongerWay() {
		LineBrief brief = Briefs.eastward(ON_THE_MOUNTAIN, IN_THE_VALLEY, mountain(150, 0.3));
		TrackClimb climb = new TrackClimb.WithGrade(TOP, VALLEY, 0.12);
		SearchResult result = RouteSearch.find(brief, LIMITS, 1, new NodeBudget(Long.MAX_VALUE), new HardPlaces(), climb);
		assertTrue(RouteSearch.length(assertInstanceOf(SearchResult.Found.class, result).path())
			>= (TOP - VALLEY - 2) / 0.12);
	}

	@Test
	void aLineFromASteepMountainFits() {
		LineBrief brief = Briefs.eastward(ON_THE_MOUNTAIN, IN_THE_VALLEY, mountain(150, 0.3));
		assertInstanceOf(FitOutcome.Fitted.class, LineSurvey.survey(brief, LIMITS, Briefs::work));
	}

	@Test
	void aStationAtACliffIsTheReasonOfTheRefusal() {
		LineBrief brief = Briefs.eastward(ON_THE_MOUNTAIN, IN_THE_VALLEY, mountain(40, 10));
		FitOutcome outcome = LineSurvey.survey(brief, LIMITS, Briefs::work);
		assertEquals(Cliffs.IN_FRONT_OF_A_STATION, assertInstanceOf(FitOutcome.Unfit.class, outcome).reason());
	}

	@Test
	void levelGroundIsNoCliff() {
		assertEquals(false, Cliffs.areInFrontOfAStation(Briefs.eastward(new Vec3d(0.5, VALLEY, 0.5), IN_THE_VALLEY,
			FakeTerrain.flat())));
	}
}
