package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class CraftControlsTest {
	private static final MovementProfile PLANE = SampleCraft.AIRCRAFT.profile(SampleCraft.AIRCRAFT.length());
	private static final CraftControl STEEP_DOWN = new CraftControl(0, 0, 0, 20, false);

	private static CraftMotion low(double height, double speed) {
		return new CraftMotion(new Vec3d(0, height, 0), 0, 10, 0, speed);
	}

	@Test
	void throttleStaysWhereThePlayerLeavesIt() {
		double half = 0;
		while (half < 0.5) {
			half = Lever.throttle(half, true, false);
		}
		assertEquals(half, Lever.throttle(half, false, false));
		assertEquals(1, Lever.throttle(1, true, false));
		assertEquals(0, Lever.throttle(0, false, true));
	}

	@Test
	void engineOfAShipHasFiveSteps() {
		double power = -1;
		int steps = 1;
		while (power < 1) {
			double next = Lever.engineStep(power, true, false);
			assertTrue(next > power);
			power = next;
			steps++;
		}
		assertEquals(5, steps);
		assertEquals(1, Lever.engineStep(1, true, false));
		assertEquals(-1, Lever.engineStep(-1, false, true));
	}

	@Test
	void clientCannotSendMoreMovesThanTime() {
		MoveAllowance allowance = new MoveAllowance(0);
		int accepted = 0;
		for (int i = 0; i < 100; i++) {
			accepted += allowance.take(0) ? 1 : 0;
		}
		assertEquals(20, accepted);
		assertFalse(allowance.take(40));
		assertTrue(allowance.take(60));
	}

	@Test
	void steadyClientIsNeverRefused() {
		MoveAllowance allowance = new MoveAllowance(0);
		for (int tick = 1; tick <= 1000; tick++) {
			assertTrue(allowance.take(tick * 50L), "tick " + tick);
		}
	}

	@Test
	void deckSpotTurnsWithTheHull() {
		Vec3d hull = new Vec3d(100, 62, 200);
		DeckSpot bow = new DeckSpot(30, 2);
		assertTrue(bow.world(hull, 0, 2).subtract(new Vec3d(98, 64, 230)).length() < 1.0E-9);
		assertTrue(bow.world(hull, 90, 2).subtract(new Vec3d(70, 64, 198)).length() < 1.0E-9);
		DeckSpot found = DeckSpot.at(bow.world(hull, 37, 2), hull, 37);
		assertTrue(found.distance(bow) < 1.0E-9);
	}

	@Test
	void walkerStaysOnTheDeck() {
		DeckSpot spot = new DeckSpot(0, 0);
		for (int i = 0; i < 1000; i++) {
			spot = spot.walk(0, 0, true, false, false, true, 64, 7);
		}
		assertEquals(31.5, spot.along(), 1.0E-9);
		assertEquals(3, spot.across(), 1.0E-9);
	}

	@Test
	void landingHelpMakesASoftLanding() {
		Movement movement = new WingMovement();
		TestGround ground = TestGround.flat();
		CraftMotion motion = low(7, PLANE.minSpeed());
		double steepest = 0;
		for (int i = 0; i < 400 && motion.position().y() > 0; i++) {
			double before = motion.position().y();
			motion = movement.step(motion, LandingHelp.guide(motion, STEEP_DOWN, PLANE, ground), PLANE, ground);
			steepest = i < 10 ? 0 : Math.max(steepest, before - motion.position().y());
		}
		assertEquals(0, motion.position().y());
		assertTrue(steepest < 0.15, "falls " + steepest + " in one tick");
	}

	@Test
	void landingHelpWorksOnlyWithASafeSpeedAngleAndGround() {
		TestGround flat = TestGround.flat();
		TestGround hill = TestGround.heights((x, z) -> z > 30 ? 5 : 0);
		assertTrue(LandingHelp.isLanding(low(5, 0.9), STEEP_DOWN, PLANE, flat));
		assertFalse(LandingHelp.isLanding(low(5, 1.8), STEEP_DOWN, PLANE, flat));
		assertFalse(LandingHelp.isLanding(low(20, 0.9), STEEP_DOWN, PLANE, flat));
		assertFalse(LandingHelp.isLanding(low(5, 0.9), new CraftControl(0, 0, 0, 50, false), PLANE, flat));
		assertFalse(LandingHelp.isLanding(low(5, 0.9), new CraftControl(1, 0, 0, -10, false), PLANE, flat));
		assertFalse(LandingHelp.isLanding(low(5, 0.9), STEEP_DOWN, PLANE, hill));
	}

	@Test
	void longShipHasNineParts() {
		assertEquals(9, SampleCraft.SHIP.partCount(64));
		assertEquals(0, SampleCraft.TANK.partCount(6));
		assertEquals(-28.5, SampleCraft.SHIP.partOffset(64, 0));
		assertEquals(28.5, SampleCraft.SHIP.partOffset(64, 8));
	}
}
