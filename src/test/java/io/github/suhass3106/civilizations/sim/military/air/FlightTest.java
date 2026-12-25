package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.WingMovement;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.function.DoubleBinaryOperator;
import org.junit.jupiter.api.Test;

class FlightTest {
	private static final MovementProfile PLANE = new MovementProfile("wing", 0.9, 1.8, 0.008, 2.5, 0.5, 0);
	private static final Strip STRIP = new Strip(new Vec3d(0, 64, 0), new Vec3d(0, 64, 80));
	private static final int LONGEST = 6000;

	private final WingMovement movement = new WingMovement();
	private CraftMotion motion = CraftMotion.at(STRIP.start(), STRIP.yaw());
	private Manoeuvre manoeuvre = Manoeuvre.TAKE_OFF;

	private static MotionGround ground(DoubleBinaryOperator height) {
		return new MotionGround() {
			@Override
			public double height(double x, double z) {
				return height.applyAsDouble(x, z);
			}

			@Override
			public double waterDepth(double x, double z) {
				return 0;
			}

			@Override
			public boolean ready(int chunkX, int chunkZ) {
				return true;
			}
		};
	}

	private static final MotionGround FLAT = ground((x, z) -> 64);

	private void tick(Vec3d target, MotionGround ground) {
		manoeuvre = Flight.next(manoeuvre, motion, target, STRIP, ground);
		CraftControl control = Flight.steer(manoeuvre, motion, target, STRIP, PLANE, ground);
		motion = movement.step(motion, control, PLANE, ground);
	}

	private void flyUntil(Manoeuvre wanted, Vec3d target, MotionGround ground) {
		for (int tick = 0; tick < LONGEST && manoeuvre != wanted; tick++) {
			tick(target, ground);
		}
		assertEquals(wanted, manoeuvre);
	}

	private void land() {
		for (int tick = 0; tick < LONGEST && !Flight.hasLanded(manoeuvre, motion, FLAT); tick++) {
			tick(STRIP.start(), FLAT);
		}
		assertTrue(Flight.hasLanded(manoeuvre, motion, FLAT), manoeuvre + " " + motion);
	}

	@Test
	void takeOffFitsTheRunway() {
		while (motion.position().y() <= 64) {
			tick(new Vec3d(0, 64, 2000), FLAT);
		}
		assertTrue(motion.position().z() < STRIP.length(), "left the ground at " + motion.position());
	}

	@Test
	void aircraftFliesOverAMountain() {
		MotionGround mountain = ground((x, z) -> 64 + Math.max(0, 120 - Math.abs(z - 900) / 2));
		flyUntil(Manoeuvre.CRUISE, new Vec3d(0, 64, 2000), mountain);
		while (manoeuvre == Manoeuvre.CRUISE) {
			tick(new Vec3d(0, 64, 2000), mountain);
			double height = motion.position().y() - mountain.height(motion.position().x(), motion.position().z());
			assertTrue(height > Flight.LOWEST_HEIGHT, "height " + height + " at " + motion.position());
		}
	}

	@Test
	void attackRunEndsAboveTheGround() {
		Vec3d target = new Vec3d(300, 64, 900);
		flyUntil(Manoeuvre.ATTACK_RUN, target, FLAT);
		flyUntil(Manoeuvre.TURN_AWAY, target, FLAT);
		double lowest = motion.position().y();
		while (manoeuvre == Manoeuvre.TURN_AWAY) {
			tick(target, FLAT);
			lowest = Math.min(lowest, motion.position().y());
		}
		assertTrue(lowest > 66, "lowest " + lowest);
		flyUntil(Manoeuvre.ATTACK_RUN, target, FLAT);
	}

	@Test
	void aircraftLandsAndStopsOnTheRunwayFromEachSide() {
		for (int degrees = 0; degrees < 360; degrees += 45) {
			double angle = Math.toRadians(degrees);
			motion = new CraftMotion(new Vec3d(700 * Math.cos(angle), 124, 700 * Math.sin(angle)), degrees, 0, 0, 1.8);
			manoeuvre = Manoeuvre.RETURN;
			land();
			Vec3d at = motion.position();
			assertTrue(STRIP.aside(at) <= 4, degrees + " beside the runway: " + at);
			assertTrue(STRIP.along(at) >= -1 && STRIP.along(at) <= STRIP.length(), degrees + " past the runway: " + at);
		}
	}

	@Test
	void fuelForTheWayHomeGrowsWithTheDistance() {
		double near = Flight.fuelToGetHome(new Vec3d(0, 100, 0), STRIP, 0.02);
		double far = Flight.fuelToGetHome(new Vec3d(0, 100, 3000), STRIP, 0.02);
		assertTrue(near > 0);
		assertEquals(3000 * 0.02, far - near, 1e-6);
	}
}
