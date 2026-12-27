package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class EmptyFlightTest {
	private static final CraftShape PLANE = SampleCraft.AIRCRAFT.shape();
	private static final CraftShape HELICOPTER = new CraftShape("helicopter", CraftKind.HOVER, 9, 3, 3, 0.8, 0.9, 3, 0,
		CraftShape.Take.PROPELLER, CraftShape.inTheMiddle(0.8), CraftShape.Handling.PROPELLER, Weight.LIGHT);
	private static final Vec3d HIGH = new Vec3d(0, 60, 0);
	private static final int SECOND = 20;

	private static CraftMotion after(EmptyFlight flight, CraftMotion start, CraftShape shape, int ticks, MotionGround ground) {
		CraftMotion now = start;
		for (int i = 0; i < ticks; i++) {
			now = flight.step(now, shape, ground).motion();
		}
		return now;
	}

	@Test
	void planeGlidesAndItsNoseFalls() {
		CraftMotion now = new CraftMotion(HIGH, 0, 0, 0, 1.5);
		EmptyFlight flight = new EmptyFlight(now.velocity());
		double pitch = 0;
		double impact = 0;
		int ticks = 0;
		while (impact == 0 && ticks < 1000) {
			EmptyFlight.Step step = flight.step(now, PLANE, TestGround.flat());
			now = step.motion();
			impact = step.impact();
			ticks++;
			if (ticks % SECOND == 0 && impact == 0) {
				assertTrue(now.pitch() > pitch, "the nose does not fall in tick " + ticks);
				pitch = now.pitch();
			}
		}
		assertTrue(now.position().z() > 60, "way ahead " + now.position().z());
		assertTrue(now.pitch() > 10, "pitch at the ground " + now.pitch());
		assertTrue(impact > 0.35, "impact " + impact);
	}

	@Test
	void helicopterFallsFasterWithTimeAndTurns() {
		EmptyFlight flight = new EmptyFlight(new Vec3d(0, 0, 0.5));
		CraftMotion start = CraftMotion.at(HIGH, 0);
		CraftMotion first = after(flight, start, HELICOPTER, SECOND, TestGround.flat());
		CraftMotion second = after(flight, first, HELICOPTER, SECOND, TestGround.flat());
		double fallOfTheFirst = start.position().y() - first.position().y();
		double fallOfTheSecond = first.position().y() - second.position().y();
		assertTrue(fallOfTheFirst > 2, "first second " + fallOfTheFirst);
		assertTrue(fallOfTheSecond > 2 * fallOfTheFirst, "second second " + fallOfTheSecond);
		assertTrue(second.position().z() > 10, "it keeps its way: " + second.position().z());
		assertTrue(Math.abs(second.yaw() - first.yaw()) > 20, "it turns");
	}

	@Test
	void helicopterHitsHard() {
		EmptyFlight flight = new EmptyFlight(Vec3d.ZERO);
		CraftMotion now = CraftMotion.at(HIGH, 0);
		EmptyFlight.Step step = flight.step(now, HELICOPTER, TestGround.flat());
		while (step.impact() == 0) {
			step = flight.step(step.motion(), HELICOPTER, TestGround.flat());
		}
		assertTrue(step.impact() > 1, "impact " + step.impact());
		assertEquals(0, step.motion().position().y(), 1.0E-6);
	}

	@Test
	void aircraftOnTheGroundStays() {
		CraftMotion parked = CraftMotion.at(Vec3d.ZERO, 40);
		for (CraftShape shape : new CraftShape[]{PLANE, HELICOPTER}) {
			assertEquals(parked, after(new EmptyFlight(Vec3d.ZERO), parked, shape, 40, TestGround.flat()));
		}
	}

	@Test
	void rollingPlaneStopsWithoutAnImpact() {
		CraftMotion now = new CraftMotion(Vec3d.ZERO, 0, 0, 0, 0.8);
		EmptyFlight flight = new EmptyFlight(now.velocity());
		for (int i = 0; i < 200; i++) {
			EmptyFlight.Step step = flight.step(now, PLANE, TestGround.flat());
			assertEquals(0, step.impact(), 1.0E-9);
			now = step.motion();
		}
		assertEquals(0, now.speed(), 1.0E-9);
	}

	@Test
	void hillStopsThePlane() {
		CraftMotion now = new CraftMotion(HIGH, 0, 0, 0, 1.5);
		EmptyFlight flight = new EmptyFlight(now.velocity());
		TestGround hill = TestGround.heights((x, z) -> z > 20 ? 100 : 0);
		double impact = 0;
		for (int i = 0; i < 40 && impact == 0; i++) {
			EmptyFlight.Step step = flight.step(now, PLANE, hill);
			now = step.motion();
			impact = step.impact();
		}
		assertTrue(impact > 1, "impact " + impact);
	}

	@Test
	void aircraftWaitsWhenItsLandIsNotReady() {
		TestGround nothing = TestGround.flat().readyWhere((x, z) -> false);
		CraftMotion now = new CraftMotion(HIGH, 0, 0, 0, 1.5);
		assertEquals(now, after(new EmptyFlight(now.velocity()), now, PLANE, 20, nothing));
		assertEquals(now, after(new EmptyFlight(now.velocity()), now, HELICOPTER, 20, nothing));
	}
}
