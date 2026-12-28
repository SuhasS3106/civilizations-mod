package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class SteeredFlightTest {
	private static double angleDegrees(Vec3d a, Vec3d b) {
		return Math.toDegrees(Math.acos(Math.clamp(a.normalize().dot(b.normalize()), -1.0, 1.0)));
	}

	@Test
	void itTurnsAtMostThreeDegreesInATick() {
		SteeredFlight start = new SteeredFlight(Vec3d.ZERO, new Vec3d(0, 0, 1),
			new Vec3d(0, 0, SteeredFlight.SLOWEST), SteeredFlight.SLOWEST, SteeredFlight.FULL);
		SteeredFlight next = start.next(new Vec3d(1, 0, 0), 0);
		assertEquals(3.0, angleDegrees(start.nose(), next.nose()), 0.01);
	}

	@Test
	void itTurnsLessWhenItIsFast() {
		SteeredFlight start = new SteeredFlight(Vec3d.ZERO, new Vec3d(0, 0, 1),
			new Vec3d(0, 0, SteeredFlight.FASTEST), SteeredFlight.FASTEST, SteeredFlight.FULL);
		SteeredFlight next = start.next(new Vec3d(1, 0, 0), 0);
		assertEquals(1.25, angleDegrees(start.nose(), next.nose()), 0.01);
	}

	@Test
	void thePathFollowsTheNose() {
		SteeredFlight start = SteeredFlight.launch(Vec3d.ZERO, new Vec3d(0, 0, 1));
		SteeredFlight next = start.next(new Vec3d(1, 0, 0), 0);
		double noseAngle = angleDegrees(start.nose(), next.nose());
		double pathAngle = angleDegrees(start.speed(), next.speed());
		assertTrue(pathAngle > 0);
		assertTrue(pathAngle < noseAngle);
	}

	@Test
	void itCannotStop() {
		SteeredFlight flight = SteeredFlight.launch(Vec3d.ZERO, new Vec3d(0, 0, 1));
		for (int i = 0; i < 200; i++) {
			flight = flight.next(new Vec3d(0, 0, 1), -1);
		}
		assertEquals(SteeredFlight.SLOWEST, flight.pace(), 1.0E-6);
	}

	@Test
	void itCannotBeFasterThanTheLimit() {
		SteeredFlight flight = SteeredFlight.launch(Vec3d.ZERO, new Vec3d(0, 0, 1));
		for (int i = 0; i < 50; i++) {
			flight = flight.next(new Vec3d(0, 0, 1), 1);
		}
		assertEquals(SteeredFlight.FASTEST, flight.pace(), 1.0E-6);
	}

	@Test
	void twelveSecondsAtTheMiddleSpeed() {
		SteeredFlight flight = SteeredFlight.launch(Vec3d.ZERO, new Vec3d(0, 0, 1));
		int ticks = 0;
		while (flight.hasFuel()) {
			flight = flight.next(new Vec3d(0, 0, 1), 0);
			ticks++;
		}
		assertEquals(240, ticks);
		assertEquals(0.0, flight.fuelShare(), 1.0E-6);
	}

	@Test
	void highSpeedUsesMoreFuel() {
		SteeredFlight flight = new SteeredFlight(Vec3d.ZERO, new Vec3d(0, 0, 1),
			new Vec3d(0, 0, SteeredFlight.FASTEST), SteeredFlight.FASTEST, SteeredFlight.FULL);
		int ticks = 0;
		while (flight.hasFuel()) {
			flight = flight.next(new Vec3d(0, 0, 1), 0);
			ticks++;
		}
		assertTrue(ticks == 120 || ticks == 121, "ticks=" + ticks);
	}

	@Test
	void withoutFuelItFalls() {
		SteeredFlight empty = new SteeredFlight(new Vec3d(0, 50, 0), new Vec3d(0, 0, 1),
			new Vec3d(0, 0, SteeredFlight.MIDDLE), SteeredFlight.MIDDLE, 0.0);
		assertFalse(empty.hasFuel());
		SteeredFlight next = empty.next(new Vec3d(0, 1, 0), 1);
		assertEquals(-0.05, next.speed().y(), 1.0E-6);
		assertEquals(0.0, angleDegrees(next.nose(), next.speed()), 1.0E-5);
	}
}
