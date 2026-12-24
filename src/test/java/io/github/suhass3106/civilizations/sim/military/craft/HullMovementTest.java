package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class HullMovementTest {
	private static final MovementProfile SHIP = new MovementProfile("hull", 0, 0.6, 0.01, 1, 0, 5);
	private static final double HALF_LENGTH = 32;
	private static final TestGround SHORE = TestGround.depths((x, z) -> z >= 100 ? 2 : 10);
	private final Movement movement = new HullMovement(HALF_LENGTH);

	private CraftMotion sail(CraftMotion motion, double power, double turn, MotionGround ground, int ticks) {
		for (int i = 0; i < ticks; i++) {
			motion = movement.step(motion, new CraftControl(power, turn, 0, 0, false), SHIP, ground);
		}
		return motion;
	}

	@Test
	void shipStopsInShallowWater() {
		CraftMotion end = sail(CraftMotion.at(Vec3d.ZERO, 0), 1, 0, SHORE, 300);
		assertEquals(0, end.speed());
		assertTrue(end.position().z() + HALF_LENGTH < 100, "the bow stays in deep water");
		assertTrue(end.position().z() > 60, "the ship goes near the shore");
	}

	@Test
	void shipBacksAwayFromTheShore() {
		CraftMotion stopped = sail(CraftMotion.at(Vec3d.ZERO, 0), 1, 0, SHORE, 300);
		CraftMotion end = sail(stopped, -1, 0, SHORE, 100);
		assertTrue(end.position().z() < stopped.position().z() - 5, "moved to " + end.position());
	}

	@Test
	void sternDoesNotTurnIntoTheShore() {
		TestGround bank = TestGround.depths((x, z) -> x >= 5 ? 2 : 10);
		CraftMotion motion = CraftMotion.at(Vec3d.ZERO, 0);
		for (int i = 0; i < 400; i++) {
			motion = movement.step(motion, new CraftControl(0.5, 1, 0, 0, false), SHIP, bank);
			Vec3d stern = motion.position().subtract(Heading.forward(motion.yaw(), 0).scale(HALF_LENGTH));
			assertTrue(stern.x() < 5, "tick " + i + ": stern at " + stern);
		}
	}

	@Test
	void shipNeedsSpeedToTurn() {
		CraftMotion end = sail(CraftMotion.at(Vec3d.ZERO, 0), 0, 1, SHORE, 50);
		assertEquals(0, end.yaw(), 1e-9);
	}
}
