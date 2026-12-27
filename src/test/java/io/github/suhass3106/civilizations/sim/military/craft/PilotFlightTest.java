package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Levers;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class PilotFlightTest {
	private static final PilotLimits JET = new PilotLimits(1.3, 2, 3.2, 1.3 * 1.3 / 80, 75, 200, true);
	private static final PilotLimits EMPTY_JET = new PilotLimits(1.3, 2, 3.2, 1.3 * 1.3 / 80, 75, 200, false);
	private static final Levers FULL = new Levers(1, false, false);
	private static final Levers BOOST = new Levers(1, true, false);
	private static final Levers IDLE = new Levers(0, false, false);
	private static final Levers BACK = new Levers(0, false, false, true);
	private static final double TICK = 0.05;
	private static final Vec3d HIGH = new Vec3d(0, 200, 0);

	private final PilotStick stick = new PilotStick();

	private static Flight flying(double pitch, double roll, double speed) {
		return Flight.of(new CraftMotion(HIGH, 0, pitch, roll, speed));
	}

	private static Flight parked() {
		return Flight.of(CraftMotion.at(Vec3d.ZERO, 0));
	}

	private Flight step(Flight now, double pull, double roll, Levers levers, PilotLimits limits, MotionGround ground) {
		stick.push(pull, roll, limits);
		Attitude next = stick.turn(now.attitude(), 0, TICK, new PilotStick.Situation(now.speed(),
			PilotMovement.isOnGround(now.position(), ground), PilotMovement.mustTurnAway(now, ground)), limits);
		Flight after = PilotMovement.step(now, next, levers, limits, ground);
		assertTrue(PilotCheck.accepts(now.motion(), after.motion(), limits, levers.boost(),
			PilotMovement.isOnGround(now.position(), ground)), "the server refuses " + now.motion() + " -> " + after.motion());
		return after;
	}

	private Flight fly(Flight now, int ticks, double pull, double roll, Levers levers) {
		Flight flight = now;
		for (int i = 0; i < ticks; i++) {
			flight = step(flight, pull, roll, levers, JET, TestGround.flat());
		}
		return flight;
	}

	private double takeOffRun(Levers levers) {
		Flight flight = parked();
		for (int i = 0; i < 400 && flight.position().y() <= 0.01; i++) {
			flight = step(flight, flight.speed() >= JET.minSpeed() ? 5 : 0, 0, levers, JET, TestGround.flat());
		}
		return flight.position().z();
	}

	@Test
	void anglesSurviveTheAttitude() {
		for (double yaw = -170; yaw <= 170; yaw += 34) {
			for (double pitch = -80; pitch <= 80; pitch += 20) {
				for (double roll = -170; roll <= 170; roll += 34) {
					Attitude attitude = Attitude.of(yaw, pitch, roll);
					assertEquals(yaw, attitude.yaw(), 1.0E-6);
					assertEquals(pitch, attitude.pitch(), 1.0E-6);
					assertEquals(roll, attitude.roll(), 1.0E-6);
				}
			}
		}
	}

	@Test
	void turnsGoToTheCorrectSide() {
		Attitude south = Attitude.of(0, 0, 0);
		assertEquals(-10, south.pitchUp(10).pitch(), 1.0E-6);
		assertEquals(10, south.rollRight(10).roll(), 1.0E-6);
		assertEquals(10, south.yawRight(10).yaw(), 1.0E-6);
		assertEquals(10, south.turnRight(10).yaw(), 1.0E-6);
		assertEquals(10, south.tipDown(10).pitch(), 1.0E-6);
	}

	@Test
	void jetTakesOffInFortyBlocks() {
		assertEquals(42, takeOffRun(FULL), 4);
	}

	@Test
	void boosterMakesTheRunShorter() {
		assertTrue(takeOffRun(BOOST) < 24, "run");
	}

	@Test
	void lookingDownOnTheRunwayDoesNotStopTheJet() {
		Flight flight = parked();
		for (int i = 0; i < 100; i++) {
			flight = step(flight, -20, 0, FULL, JET, TestGround.flat());
		}
		assertEquals(JET.maxSpeed(), flight.speed(), 1.0E-6);
		assertEquals(0, flight.attitude().pitch(), 1.0E-6);
	}

	@Test
	void wheelsRollOverOneBlock() {
		TestGround bumps = TestGround.heights((x, z) -> Math.floorMod((int) Math.floor(z), 12) < 4 ? 1 : 0);
		Flight flight = parked();
		for (int i = 0; i < 100; i++) {
			flight = step(flight, 0, 0, FULL, JET, bumps);
		}
		assertEquals(JET.maxSpeed(), flight.speed(), 1.0E-6);
	}

	@Test
	void wallStopsTheJet() {
		TestGround wall = TestGround.heights((x, z) -> z > 60 ? 5 : 0);
		Flight flight = parked();
		for (int i = 0; i < 200; i++) {
			flight = step(flight, 0, 0, FULL, JET, wall);
		}
		assertTrue(flight.position().z() <= 60, "z " + flight.position().z());
	}

	@Test
	void fullPullMakesALoop() {
		Flight flight = flying(0, 0, 2);
		boolean inverted = false;
		int ticks = 0;
		do {
			flight = step(flight, 20, 0, FULL, JET, TestGround.flat());
			inverted |= flight.attitude().up().y() < -0.9;
			ticks++;
		} while (ticks < 60 || ticks < 200 && flight.attitude().nose().z() < 0.99);
		assertTrue(inverted, "the jet was upside down");
		assertTrue(ticks < 140, "ticks " + ticks);
		assertTrue(flight.speed() > 1, "speed " + flight.speed());
	}

	@Test
	void mouseSidewaysMakesABarrelRoll() {
		Flight flight = flying(0, 0, 2);
		boolean inverted = false;
		for (int i = 0; i < 40; i++) {
			flight = step(flight, 0, 40, FULL, JET, TestGround.flat());
			inverted |= flight.attitude().up().y() < -0.9;
		}
		assertTrue(inverted, "the jet was upside down");
	}

	@Test
	void bankTurnsTheNose() {
		assertTrue(fly(flying(0, 60, 2), 40, 0, 0, FULL).attitude().yaw() > 20, "right");
		assertTrue(fly(flying(0, -60, 2), 40, 0, 0, FULL).attitude().yaw() < -20, "left");
	}

	@Test
	void diveIsFasterAndClimbIsSlower() {
		assertTrue(fly(flying(60, 0, 2), 60, 0, 0, FULL).speed() > 2.2, "dive");
		assertTrue(fly(flying(-80, 0, 2), 60, 0, 0, FULL).speed() < 1.7, "climb");
	}

	@Test
	void boosterIsFastAndFades() {
		Flight fast = fly(flying(0, 0, 2), 60, 0, 0, BOOST);
		assertEquals(3.2, fast.speed(), 0.05);
		Flight after = fly(fast, 5, 0, 0, FULL);
		assertTrue(after.speed() > 2.9, "the speed fades slowly: " + after.speed());
		assertEquals(2, fly(fast, 200, 0, 0, FULL).speed(), 0.05);
	}

	@Test
	void boosterNeedsFuel() {
		Flight flight = flying(0, 0, 2);
		for (int i = 0; i < 20; i++) {
			flight = step(flight, 0, 0, BOOST, EMPTY_JET, TestGround.flat());
		}
		assertTrue(flight.speed() < 2, "speed " + flight.speed());
	}

	@Test
	void slowJetDropsItsNose() {
		Flight flight = fly(flying(-10, 0, 0.4), 40, 0, 0, IDLE);
		assertTrue(flight.attitude().pitch() > 0, "pitch " + flight.attitude().pitch());
		assertTrue(flight.position().y() < HIGH.y(), "height " + flight.position().y());
	}

	@Test
	void jetLandsAndStops() {
		Flight flight = Flight.of(new CraftMotion(new Vec3d(0, 10, 0), 0, 10, 0, 1.3));
		for (int i = 0; i < 400; i++) {
			boolean down = PilotMovement.isOnGround(flight.position(), TestGround.flat());
			flight = step(flight, 0, 0, new Levers(0, false, down), JET, TestGround.flat());
		}
		assertEquals(0, flight.position().y(), 0.01);
		assertEquals(0, flight.speed(), 1.0E-6);
		assertEquals(0, flight.attitude().pitch(), 1.0E-6);
	}

	@Test
	void jetNeverEntersMissingLand() {
		TestGround edge = TestGround.flat().readyWhere((x, z) -> z < 10);
		Flight flight = flying(0, 0, 3.2);
		for (int i = 0; i < 400; i++) {
			flight = step(flight, 0, 0, BOOST, JET, edge);
			assertTrue(flight.position().z() < 160, "z " + flight.position().z());
		}
	}

	@Test
	void serverRefusesCheats() {
		CraftMotion before = new CraftMotion(HIGH, 0, 0, 0, 2);
		CraftMotion far = new CraftMotion(HIGH.add(new Vec3d(0, 0, 50)), 0, 0, 0, 2);
		CraftMotion fast = new CraftMotion(HIGH.add(new Vec3d(0, 0, 3)), 0, 0, 0, 3);
		CraftMotion turned = new CraftMotion(HIGH, 90, 0, 0, 2);
		assertFalse(PilotCheck.accepts(before, far, JET, true, false), "far");
		assertFalse(PilotCheck.accepts(before, fast, JET, true, false), "fast");
		assertFalse(PilotCheck.accepts(before, turned, JET, false, false), "turned");
		assertFalse(PilotCheck.accepts(before, new CraftMotion(HIGH, 0, Double.NaN, 0, 2), JET, false, false),
			"not a number");
	}

	@Test
	void planeGoesBackOnTheGround() {
		Flight flight = fly(parked(), 20, 0, 0, BACK);
		assertEquals(-0.1, flight.speed(), 1.0E-6);
		assertTrue(flight.position().z() < -1, "z " + flight.position().z());
		assertEquals(0, fly(flight, 20, 0, 0, IDLE).speed(), 1.0E-6);
	}

	@Test
	void backwardKeyBrakesFirst() {
		Flight rolling = Flight.of(new CraftMotion(Vec3d.ZERO, 0, 0, 0, 0.8));
		assertTrue(fly(rolling, 15, 0, 0, BACK).speed() < fly(rolling, 15, 0, 0, IDLE).speed() - 0.3, "brakes");
	}

	@Test
	void wallStopsTheReverse() {
		TestGround wall = TestGround.heights((x, z) -> z < -2 ? 5 : 0);
		Flight flight = parked();
		for (int i = 0; i < 100; i++) {
			flight = step(flight, 0, 0, BACK, JET, wall);
		}
		assertTrue(flight.position().z() >= -2, "z " + flight.position().z());
	}

	@Test
	void planeDoesNotGoBackInTheAir() {
		Flight flight = flying(-80, 0, 0.3);
		for (int i = 0; i < 100; i++) {
			flight = step(flight, 0, 0, BACK, JET, TestGround.flat());
			assertTrue(flight.speed() >= 0, "speed " + flight.speed());
		}
	}

	@Test
	void serverAcceptsTheReverseOnlyOnTheGround() {
		CraftMotion before = CraftMotion.at(HIGH, 0);
		CraftMotion back = new CraftMotion(HIGH.add(new Vec3d(0, 0, -0.1)), 0, 0, 0, -0.1);
		assertTrue(PilotCheck.accepts(before, back, JET, false, true), "on the ground");
		assertFalse(PilotCheck.accepts(before, back, JET, false, false), "in the air");
		assertFalse(PilotCheck.accepts(before, new CraftMotion(HIGH, 0, 0, 0, -0.5), JET, false, true), "too fast");
	}
}
