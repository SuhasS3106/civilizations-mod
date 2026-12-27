package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class RotorFlightTest {
	private static final PilotLimits LIMITS = new PilotLimits(0, 0.9, 0, 0, 60, 120, true);
	private static final PilotLimits NO_FUEL = new PilotLimits(0, 0.9, 0, 0, 60, 120, false);
	private static final Vec3d HIGH = new Vec3d(0, 100, 0);
	private static final int FRAMES_IN_A_TICK = 3;
	private static final double FRAME = 0.05 / FRAMES_IN_A_TICK;

	private final RotorStick stick = new RotorStick();

	private record Keys(double pitchUp, double rollRight, double pedal, double ahead, double lift) {
	}

	private static final Keys NONE = new Keys(0, 0, 0, 0, 0);
	private static final Keys UP = new Keys(0, 0, 0, 0, 1);
	private static final Keys DOWN = new Keys(0, 0, 0, 0, -1);
	private static final Keys AHEAD = new Keys(0, 0, 0, 1, 0);

	private static Flight at(Vec3d place) {
		return new Flight(place, Attitude.of(0, 0, 0), Vec3d.ZERO, 0);
	}

	private Flight fly(Flight start, int ticks, Keys keys, PilotLimits limits, MotionGround ground) {
		Flight now = start;
		for (int i = 0; i < ticks; i++) {
			Attitude attitude = now.attitude();
			stick.push(keys.pitchUp(), keys.rollRight());
			for (int frame = 0; frame < FRAMES_IN_A_TICK; frame++) {
				attitude = stick.turn(attitude, keys.pedal(), keys.ahead(), FRAME,
					PilotMovement.isOnGround(now.position(), ground), now.speed() / LIMITS.maxSpeed());
			}
			Flight next = RotorMovement.step(now, attitude, keys.lift(), limits, ground);
			assertTrue(RotorCheck.accepts(now.motion(), next.motion(), limits),
				"the server refuses " + now.motion() + " -> " + next.motion());
			now = next;
		}
		return now;
	}

	private Flight fly(Flight start, int ticks, Keys keys) {
		return fly(start, ticks, keys, LIMITS, TestGround.flat());
	}

	@Test
	void noseDownMovesAhead() {
		Flight flight = fly(at(HIGH), 60, new Keys(-3, 0, 0, 0, 0));
		assertTrue(flight.attitude().pitch() > 25, "pitch " + flight.attitude().pitch());
		assertTrue(flight.position().z() > 20, "z " + flight.position().z());
		assertEquals(0.9, flight.speed(), 0.02);
	}

	@Test
	void noseUpMovesBack() {
		assertTrue(fly(at(HIGH), 60, new Keys(3, 0, 0, 0, 0)).position().z() < -20);
	}

	@Test
	void rollMovesToTheSide() {
		Flight right = RotorMovement.step(at(HIGH), Attitude.of(0, 0, 20), 0, LIMITS, TestGround.flat());
		Flight left = RotorMovement.step(at(HIGH), Attitude.of(0, 0, -20), 0, LIMITS, TestGround.flat());
		assertTrue(right.position().x() < 0, "right of south is west");
		assertTrue(left.position().x() > 0, "left of south is east");
	}

	@Test
	void forwardKeyHoldsTheCruise() {
		Flight flight = fly(at(HIGH), 100, AHEAD);
		assertEquals(25, flight.attitude().pitch(), 0.5);
		assertEquals(0.9, flight.speed(), 0.01);
		assertEquals(HIGH.y(), flight.position().y(), 1.0E-6);
	}

	@Test
	void mouseToTheSideTurnsAMovingHelicopter() {
		Flight cruise = fly(at(HIGH), 60, AHEAD);
		assertTrue(fly(cruise, 40, new Keys(0, 3, 0, 1, 0)).attitude().yaw() > 20, "it does not turn right");
	}

	@Test
	void pedalsTurnOnTheSpot() {
		Flight flight = fly(at(HIGH), 20, new Keys(0, 0, 1, 0, 0));
		assertTrue(flight.attitude().yaw() > 40, "yaw " + flight.attitude().yaw());
		assertEquals(0, flight.speed(), 1.0E-6);
	}

	@Test
	void hoversWithoutInput() {
		Flight flight = fly(fly(at(HIGH), 60, new Keys(-3, 3, 0, 0, 1)), 60, NONE);
		assertTrue(flight.speed() < 0.02, "speed " + flight.speed());
		assertEquals(0, flight.attitude().pitch(), 0.5);
		assertEquals(0, flight.attitude().roll(), 0.5);
	}

	@Test
	void spaceGoesUpAndShiftGoesDown() {
		Flight up = fly(at(HIGH), 60, UP);
		assertEquals(0.45, up.speed(), 1.0E-6);
		assertTrue(up.position().y() > HIGH.y() + 15, "height " + up.position().y());
		assertTrue(fly(up, 60, DOWN).position().y() < up.position().y() - 10, "it goes down");
	}

	@Test
	void takesOffAndLands() {
		Flight up = fly(at(Vec3d.ZERO), 40, UP);
		assertTrue(up.position().y() > 5, "height " + up.position().y());
		Flight down = fly(up, 200, DOWN);
		assertEquals(0, down.position().y(), 1.0E-6);
		assertEquals(0, down.speed(), 1.0E-6);
	}

	@Test
	void staysOnTheGroundWithTheNoseDown() {
		assertEquals(Vec3d.ZERO, fly(at(Vec3d.ZERO), 40, AHEAD).position());
	}

	@Test
	void sinksWithoutFuel() {
		Flight flight = fly(at(HIGH), 60, UP, NO_FUEL, TestGround.flat());
		assertTrue(flight.position().y() < HIGH.y() - 8, "height " + flight.position().y());
	}

	@Test
	void hillAndMissingLandStopIt() {
		TestGround hill = TestGround.heights((x, z) -> z > 20 ? 200 : 0);
		assertTrue(fly(at(HIGH), 100, AHEAD, LIMITS, hill).position().z() <= 20, "hill");
		TestGround edge = TestGround.flat().readyWhere((x, z) -> z < 1);
		assertTrue(fly(at(HIGH), 100, AHEAD, LIMITS, edge).position().z() < 16, "missing land");
	}

	@Test
	void serverRefusesCheats() {
		CraftMotion before = CraftMotion.at(HIGH, 0);
		assertFalse(RotorCheck.accepts(before, CraftMotion.at(HIGH.add(new Vec3d(0, 0, 5)), 0), LIMITS), "far");
		assertFalse(RotorCheck.accepts(before, CraftMotion.at(HIGH.add(new Vec3d(0, 5, 0)), 0), LIMITS), "high");
		assertFalse(RotorCheck.accepts(before, new CraftMotion(HIGH, 0, 60, 0, 0), LIMITS), "steep");
		assertFalse(RotorCheck.accepts(before, new CraftMotion(HIGH, 0, 0, 0, 0.9), LIMITS), "fast at once");
		assertFalse(RotorCheck.accepts(before, new CraftMotion(HIGH, Double.NaN, 0, 0, 0), LIMITS), "not a number");
	}
}
