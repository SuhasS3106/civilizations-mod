package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrackLegsTest {
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);

	private static LineBrief brief(Vec3d end, CardinalDir endOut, int tracks) {
		return new LineBrief(new JunctionSpec(START, CardinalDir.EAST), new JunctionSpec(end, endOut), FakeTerrain.flat(),
			Set.of(), 16, tracks, 1, LineCrossings.NONE);
	}

	private static List<TrackPlan> plans(LineBrief brief) {
		SearchResult found = RouteSearch.find(brief, LIMITS, RouteSearch.runOut(brief), new NodeBudget(Long.MAX_VALUE));
		return TrackLegs.through(brief, ((SearchResult.Found) found).path(), 1);
	}

	private static void assertEndsAt(Vec3d end, TrackPlan plan) {
		assertEquals(0, plan.pieces().getLast().at(plan.length()).horizontalDistance(end), 1e-6);
	}

	@Test
	void aQuarterTurnEndsExactlyAtTheStationWithRoundCurves() {
		Vec3d end = new Vec3d(400.5, 64, 400.5);
		LineBrief brief = brief(end, CardinalDir.NORTH, 5);
		List<TrackPlan> plans = plans(brief);
		assertFalse(plans.isEmpty());
		for (TrackPlan plan : plans) {
			assertEndsAt(end, plan);
			assertTrue(plan.pieces().stream().filter(piece -> !piece.isStraight())
				.allMatch(piece -> piece.length() / Math.abs(piece.turn()) >= brief.tightestCurve() - 1e-6));
		}
	}

	@Test
	void stationsOnLinesBesideEachOtherAreJoinedWithAShift() {
		Vec3d end = new Vec3d(400.5, 64, 10.5);
		List<TrackPlan> plans = plans(brief(end, CardinalDir.WEST, 1));
		assertFalse(plans.isEmpty());
		plans.forEach(plan -> assertEndsAt(end, plan));
	}

	@Test
	void stationsThatAreTooNearEachOtherGetNoPlan() {
		LineBrief brief = brief(new Vec3d(0.5, 64, 8.5), CardinalDir.EAST, 1);
		assertTrue(TrackLegs.through(brief, List.of(new Waypoint(24, 8, 64, false)), 1).isEmpty());
	}
}
