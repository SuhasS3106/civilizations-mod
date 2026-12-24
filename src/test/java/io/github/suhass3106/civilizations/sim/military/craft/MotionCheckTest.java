package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class MotionCheckTest {
	private static final MovementProfile TANK = new MovementProfile("track", 0, 0.4, 0.02, 3, 1, 0);
	private static final MovementProfile SHIP = new MovementProfile("hull", 0, 0.6, 0.01, 1, 0, 5);
	private static final MovementProfile JET = new MovementProfile("wing", 1.3, 2.8, 0.009, 2.5, 0.5, 0);
	private static final CraftMotion FLYING = new CraftMotion(new Vec3d(0, 100, 0), 0, 0, 0, 2.8);

	private static CraftMotion after(double distance, double yaw) {
		return new CraftMotion(new Vec3d(0, 100, distance), yaw, 0, 0, 2.8);
	}

	@Test
	void checkRefusesTwoTimesTheSpeed() {
		assertTrue(MotionCheck.accepts(FLYING, after(2.8, 0), JET, 1));
		assertFalse(MotionCheck.accepts(FLYING, after(5.6, 0), JET, 1));
		assertFalse(MotionCheck.accepts(FLYING, after(56, 0), JET, 10));
	}

	@Test
	void checkRefusesAFastTurn() {
		assertFalse(MotionCheck.accepts(FLYING, after(2.8, 90), JET, 1));
	}

	@Test
	void checkRefusesValuesThatAreNotNumbers() {
		assertFalse(MotionCheck.accepts(FLYING, after(Double.NaN, 0), JET, 1));
		assertFalse(MotionCheck.accepts(FLYING, after(2.8, Double.NaN), JET, 1));
	}

	@Test
	void checkAcceptsEachStepOfTheSameCode() {
		MotionGround hills = new TestGround(
			(x, z) -> Math.floor(6 * Math.sin(x / 20) + 6 * Math.cos(z / 25)),
			(x, z) -> 6 + 4 * Math.sin(x / 60),
			(x, z) -> Math.floorMod(x * 7 + z * 3, 23) != 0);
		run(new TrackMovement(), TANK, CraftMotion.at(new Vec3d(0, 6, 0), 0), hills);
		run(new HullMovement(16), SHIP, CraftMotion.at(new Vec3d(0, 0, 0), 0), hills);
		run(new WingMovement(), JET, new CraftMotion(new Vec3d(0, 60, 0), 0, 0, 0, 2), hills);
	}

	private static void run(Movement movement, MovementProfile profile, CraftMotion motion, MotionGround ground) {
		SplittableRandom random = new SplittableRandom(7);
		CraftControl control = CraftControl.idle(motion);
		for (int i = 0; i < 5000; i++) {
			if (i % 20 == 0) {
				control = new CraftControl(random.nextDouble(-1, 1), random.nextDouble(-1, 1), random.nextDouble(-180, 180),
					random.nextDouble(-90, 90), random.nextInt(8) == 0);
			}
			CraftMotion next = movement.step(motion, control, profile, ground);
			assertTrue(MotionCheck.accepts(motion, next, profile, 1), profile.kind() + " tick " + i + ": " + motion + " -> " + next);
			motion = next;
		}
	}
}
