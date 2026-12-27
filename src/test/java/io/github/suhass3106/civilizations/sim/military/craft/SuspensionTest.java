package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class SuspensionTest {
	private static final MovementProfile TANK = MovementProfile.onLand("track", 0.5, 3, Weight.HEAVY);
	private static final CraftControl NOTHING = new CraftControl(0, 0, 0, 0, false);
	private static final double LENGTH = 6;
	private static final double WIDTH = 3;

	private static CraftMotion resting(MotionGround ground, double yaw, int ticks) {
		Movement movement = new TrackMovement(1, LENGTH, WIDTH);
		CraftMotion now = CraftMotion.at(Vec3d.ZERO, yaw);
		for (int tick = 0; tick < ticks; tick++) {
			now = movement.step(now, NOTHING, TANK, ground);
		}
		return now;
	}

	private static Suspension.View after(Suspension suspension, double from, double change, int ticks) {
		double speed = from;
		for (int tick = 0; tick < ticks; tick++) {
			speed += change;
			suspension.tick(speed, TANK, Weight.HEAVY.lean());
		}
		return suspension.view(1);
	}

	@Test
	void bodyFollowsTheSlope() {
		TestGround slope = TestGround.heights((x, z) -> z / LENGTH);
		assertEquals(-9.46, resting(slope, 0, 20).pitch(), 0.05);
		assertEquals(9.46, resting(slope, 180, 20).pitch(), 0.05);
	}

	@Test
	void bodyRollsToTheLowerSide() {
		TestGround slope = TestGround.heights((x, z) -> x / WIDTH);
		assertEquals(18.4, resting(slope, 0, 20).roll(), 0.1);
		assertEquals(-18.4, resting(slope, 180, 20).roll(), 0.1);
	}

	@Test
	void bodyIsLevelAtAWallAndAtACliff() {
		assertEquals(0, resting(TestGround.heights((x, z) -> z >= 2 ? 5 : 0), 0, 20).pitch(), 1e-9);
		assertEquals(0, resting(TestGround.heights((x, z) -> z >= 2 ? -9 : 0), 0, 20).pitch(), 1e-9);
	}

	@Test
	void bodyIsStillOnAStep() {
		TestGround step = TestGround.heights((x, z) -> z >= 1 ? 1 : 0);
		CraftMotion now = resting(step, 0, 40);
		assertEquals(now, resting(step, 0, 41));
		assertEquals(0.5, now.position().y(), 1e-9);
	}

	@Test
	void bodyLeansBackAtTheStartAndForwardAtAStop() {
		assertEquals(-5, after(new Suspension(), 0, TANK.acceleration(), 20).pitch(), 1e-3);
		Suspension stops = new Suspension();
		after(stops, 0.5, 0, 40);
		assertEquals(5, after(stops, 0.5, -TANK.braking(), 20).pitch(), 1e-3);
	}

	@Test
	void bodyMovesBackAfterAShot() {
		Suspension suspension = new Suspension();
		suspension.fire();
		float first = after(suspension, 0, 0, 1).back();
		assertTrue(first > 0.1 && first <= 0.15, "moved " + first);
		assertEquals(0, after(suspension, 0, 0, 20).back(), 1e-9);
	}
}
