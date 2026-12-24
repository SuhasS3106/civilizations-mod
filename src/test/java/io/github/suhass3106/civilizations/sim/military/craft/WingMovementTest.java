package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class WingMovementTest {
	private static final MovementProfile PLANE = new MovementProfile("wing", 0.9, 1.8, 0.008, 2.5, 0.5, 0);
	private static final MovementProfile JET = new MovementProfile("wing", 1.3, 3.0, 0.009, 2.5, 0.5, 0);
	private static final Vec3d HIGH = new Vec3d(8, 100, 8);
	private final Movement movement = new WingMovement();

	private static CraftMotion flying(Vec3d at, double yaw, double speed) {
		return new CraftMotion(at, yaw, 0, 0, speed);
	}

	private static CraftControl control(double power, double noseYaw, double nosePitch) {
		return new CraftControl(power, 0, noseYaw, nosePitch, false);
	}

	@Test
	void aircraftTakesOffIn51Blocks() {
		CraftMotion motion = CraftMotion.at(Vec3d.ZERO, 0);
		while (motion.position().y() <= 0.01) {
			motion = movement.step(motion, control(1, 0, -20), PLANE, TestGround.flat());
			assertTrue(motion.position().z() < 100, "the aircraft stays on the ground");
		}
		assertEquals(51, motion.position().z(), 2);
	}

	@Test
	void aircraftNeverStopsInTheAir() {
		CraftMotion motion = flying(HIGH, 0, 1.8);
		for (int i = 0; i < 1000; i++) {
			motion = movement.step(motion, new CraftControl(-1, 0, 0, 0, true), PLANE, TestGround.flat());
			assertTrue(motion.speed() >= PLANE.minSpeed(), "tick " + i + ": speed " + motion.speed());
		}
	}

	@Test
	void aircraftCannotSpin() {
		CraftMotion motion = flying(new Vec3d(0, 390, 0), 0, 1.2);
		for (int i = 0; i < 200; i++) {
			CraftMotion next = movement.step(motion, control(1, i * 170, i % 80 < 40 ? 90 : -90), PLANE, TestGround.flat());
			assertTrue(Math.abs(next.pitch()) <= 60, "pitch " + next.pitch());
			assertTrue(Math.abs(next.roll()) <= 45, "roll " + next.roll());
			assertTrue(Math.abs(Heading.wrap(next.yaw() - motion.yaw())) <= PLANE.turnDegrees() + 1e-9, "turn");
			motion = next;
		}
	}

	@Test
	void aircraftStaysBelow400() {
		CraftMotion motion = flying(HIGH, 0, 1.8);
		for (int i = 0; i < 600; i++) {
			motion = movement.step(motion, control(1, 0, -60), PLANE, TestGround.flat());
			assertTrue(motion.position().y() <= 400, "height " + motion.position().y());
		}
		assertEquals(400, motion.position().y(), 1e-9);
	}

	@Test
	void missingChunksSlowTheAircraft() {
		TestGround ground = TestGround.flat().readyWhere((x, z) -> z < 4);
		CraftMotion motion = movement.step(flying(HIGH, 0, 1.8), control(1, 0, 0), PLANE, ground);
		assertTrue(motion.speed() < 1.8 && motion.speed() > PLANE.minSpeed(), "speed " + motion.speed());
	}

	@Test
	void aircraftCirclesWhenLandIsMissing() {
		TestGround ground = TestGround.flat().readyWhere((x, z) -> z < 10);
		for (MovementProfile profile : List.of(PLANE, JET)) {
			for (double yaw : new double[] {0, 30, -45, 70}) {
				CraftMotion motion = flying(HIGH, yaw, profile.maxSpeed());
				boolean waited = false;
				for (int i = 0; i < 2000; i++) {
					motion = movement.step(motion, control(1, yaw, 0), profile, ground);
					waited |= WingMovement.waitsForLand(motion, control(1, yaw, 0), profile, ground);
					assertTrue(motion.position().z() < 160, "tick " + i + ", yaw " + yaw + ": " + motion.position());
					assertTrue(motion.speed() >= profile.minSpeed(), "speed " + motion.speed());
				}
				assertTrue(waited, "the aircraft waits for the land");
			}
		}
	}

	@Test
	void aircraftFliesOnWhenTheLandIsReady() {
		TestGround missing = TestGround.flat().readyWhere((x, z) -> z < 10);
		CraftMotion motion = flying(HIGH, 0, 1.8);
		for (int i = 0; i < 400; i++) {
			motion = movement.step(motion, control(1, 0, 0), PLANE, missing);
		}
		for (int i = 0; i < 300; i++) {
			motion = movement.step(motion, control(1, 0, 0), PLANE, TestGround.flat());
		}
		assertTrue(motion.position().z() > 300, "position " + motion.position());
		assertEquals(1.8, motion.speed(), 1e-9);
	}

	@Test
	void aircraftStopsAtAMountain() {
		TestGround mountain = TestGround.heights((x, z) -> z >= 50 && z < 51 ? 200 : 0);
		for (double speed : new double[] {1.3, 1.8, 3.0}) {
			CraftMotion motion = flying(HIGH, 0, speed);
			for (int i = 0; i < 300; i++) {
				motion = movement.step(motion, control(1, 0, 0), JET, mountain);
				assertTrue(motion.position().z() < 50, "speed " + speed + ": " + motion.position());
			}
			assertEquals(0, motion.position().y(), 0.02);
		}
	}

	@Test
	void aircraftLandsAndStops() {
		CraftMotion motion = flying(new Vec3d(0, 10, 0), 0, 0.9);
		for (int i = 0; i < 400; i++) {
			boolean down = motion.position().y() <= 0.01;
			motion = movement.step(motion, new CraftControl(0, 0, 0, down ? 0 : 10, down), PLANE, TestGround.flat());
		}
		assertEquals(0, motion.speed());
		assertEquals(0, motion.position().y(), 1e-9);
		assertTrue(motion.position().z() > 50, "position " + motion.position());
	}
}
