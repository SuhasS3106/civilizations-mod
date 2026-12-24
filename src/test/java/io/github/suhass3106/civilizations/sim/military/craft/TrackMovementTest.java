package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class TrackMovementTest {
	private static final MovementProfile TANK = new MovementProfile("track", 0, 0.4, 0.02, 3, 1, 0);
	private static final CraftControl AHEAD = new CraftControl(1, 0, 0, 0, false);
	private final Movement movement = new TrackMovement();

	private CraftMotion drive(CraftMotion motion, CraftControl control, MotionGround ground, int ticks) {
		for (int i = 0; i < ticks; i++) {
			motion = movement.step(motion, control, TANK, ground);
		}
		return motion;
	}

	@Test
	void tankStopsAtASteepSlope() {
		CraftMotion end = drive(CraftMotion.at(Vec3d.ZERO, 0), AHEAD, TestGround.heights((x, z) -> z >= 20 ? 2 : 0), 200);
		assertTrue(end.position().z() < 20 && end.position().z() > 18, "stopped at " + end.position());
		assertEquals(0, end.speed());
		assertEquals(0, end.position().y());
	}

	@Test
	void tankClimbsStairsOfOneBlock() {
		CraftMotion end = drive(CraftMotion.at(Vec3d.ZERO, 0), AHEAD,
			TestGround.heights((x, z) -> Math.clamp(Math.floor(z) - 4, 0.0, 10.0)), 200);
		assertEquals(10, end.position().y(), 1e-9);
	}

	@Test
	void tankBacksAwayFromAWall() {
		TestGround wall = TestGround.heights((x, z) -> z >= 20 ? 2 : 0);
		CraftMotion stopped = drive(CraftMotion.at(Vec3d.ZERO, 0), AHEAD, wall, 200);
		CraftMotion end = drive(stopped, new CraftControl(-1, 0, 0, 0, false), wall, 40);
		assertTrue(end.position().z() < stopped.position().z() - 3, "moved to " + end.position());
	}

	@Test
	void tankTurnsOnTheSpot() {
		CraftMotion end = drive(CraftMotion.at(Vec3d.ZERO, 0), new CraftControl(0, 1, 0, 0, false), TestGround.flat(), 30);
		assertEquals(90, end.yaw(), 1e-9);
		assertEquals(Vec3d.ZERO, end.position());
	}
}
