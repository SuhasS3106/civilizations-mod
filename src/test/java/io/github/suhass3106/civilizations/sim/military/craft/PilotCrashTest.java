package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class PilotCrashTest {
	private static final TestGround WALL = TestGround.heights((x, z) -> z > 10 ? 30 : 0);

	private static CraftMotion at(double y, double z, double speed) {
		return new CraftMotion(new Vec3d(0, y, z), 0, 0, 0, speed);
	}

	private static double impact(CraftKind kind, CraftMotion before, Vec3d lastWay, CraftMotion after) {
		return PilotCrash.impact(kind, before, lastWay, after, WALL);
	}

	@Test
	void anAircraftThatAWallStopsHitsWithItsSpeed() {
		assertEquals(1.5, impact(CraftKind.WING, at(10, 9, 1.5), new Vec3d(0, 0, 1.5), at(10, 9.9, 0)), 1e-9);
	}

	@Test
	void freeFlightIsNoCrash() {
		assertEquals(0, impact(CraftKind.WING, at(10, 0, 1.5), new Vec3d(0, 0, 1.5), at(10, 1.5, 1.5)), 1e-9);
		assertEquals(0, impact(CraftKind.HOVER, at(10, 0, 0.8), new Vec3d(0, 0, 0.8), at(10, 0.8, 0.8)), 1e-9);
	}

	@Test
	void aLandingCountsOnlyTheSpeedDown() {
		Vec3d glide = new Vec3d(0, -0.1, 0.9);
		assertEquals(0.1, impact(CraftKind.WING, at(0.05, 0, 0.9), glide, at(0, 0.9, 0.9)), 1e-9);
		Vec3d dive = new Vec3d(0, -1, 1);
		assertEquals(1, impact(CraftKind.WING, at(0.5, 0, 1.4), dive, at(0, 1, 1)), 1e-9);
	}

	@Test
	void anAircraftOnTheGroundDoesNotCrash() {
		assertEquals(0, impact(CraftKind.WING, at(0, 9, 1), new Vec3d(0, 0, 1), at(0, 9.9, 0)), 1e-9);
	}

	@Test
	void aHelicopterCrashesIntoAWall() {
		assertEquals(0.8, impact(CraftKind.HOVER, at(10, 9.5, 0.8), new Vec3d(0, 0, 0.8), at(10, 9.5, 0)), 1e-9);
	}

	@Test
	void aHelicopterThatStopsForAnotherReasonDoesNotCrash() {
		assertEquals(0, impact(CraftKind.HOVER, at(10, 0, 0.8), new Vec3d(0, 0, 0.8), at(10, 0, 0)), 1e-9);
	}
}
