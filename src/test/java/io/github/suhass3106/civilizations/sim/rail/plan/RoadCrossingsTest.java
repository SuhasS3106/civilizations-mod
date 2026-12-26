package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class RoadCrossingsTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final Vec3d END = new Vec3d(400.5, 64, 0.5);

	private record RoadAcross(IntUnaryOperator heightAtZ) implements TerrainProbe {
		@Override
		public int groundY(int x, int z) {
			return 64;
		}

		@Override
		public boolean ocean(int x, int z) {
			return false;
		}

		@Override
		public boolean river(int x, int z) {
			return false;
		}

		@Override
		public OptionalInt roadY(int x, int z) {
			return x >= 198 && x <= 202 ? OptionalInt.of(heightAtZ.applyAsInt(z)) : OptionalInt.empty();
		}
	}

	private static FitOutcome survey(IntUnaryOperator heightAtZ) {
		return LineSurvey.survey(new RoadAcross(heightAtZ), START, CardinalDir.EAST, END, CardinalDir.WEST, Set.of(),
			LIMITS, 16);
	}

	@Test
	void roadAndRailMeetLevelOrWithRoomBetweenThem() {
		assertTrue(RoadCrossings.allowed(64.5, 64));
		assertTrue(RoadCrossings.allowed(70, 64));
		assertTrue(RoadCrossings.allowed(56, 64));
		assertFalse(RoadCrossings.allowed(67, 64));
		assertFalse(RoadCrossings.allowed(59, 64));
	}

	@Test
	void levelCrossingKeepsTheStraightLine() {
		assertInstanceOf(FitOutcome.Fitted.class, survey(z -> 64));
	}

	@Test
	void lowRoadBridgeMovesTheLineToALevelCrossing() {
		FitResult fit = assertInstanceOf(FitOutcome.Fitted.class, survey(z -> Math.abs(z) < 20 ? 68 : 64)).fit();
		assertTrue(RoadCrossings.allAllowed(new RailSpline(fit.segments()), new RoadAcross(z -> Math.abs(z) < 20 ? 68 : 64)));
	}

	@Test
	void roadThatIsTooLowEverywhereStopsTheLine() {
		FitOutcome.Unfit unfit = assertInstanceOf(FitOutcome.Unfit.class, survey(z -> 68));
		assertEquals(RoadCrossings.BAD_HEIGHT, unfit.reason());
	}
}
