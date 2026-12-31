package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrainMotionTest {
	private static final RailSettings SETTINGS = RailSettings.defaults();
	private static final double NO_SIGNAL = Double.POSITIVE_INFINITY;

	@Test
	void aRedSignalStopsATrainWithoutAnArrival() {
		TrainState train = moving();
		for (int i = 0; i < 2000; i++) {
			TrainMotion.tick(train, 500, 256, SETTINGS, false);
		}
		assertEquals(256, train.distance, 1e-9);
		assertEquals(TrainPhase.BRAKING, train.phase);
	}

	private static TrainState moving() {
		TrainState train = new TrainState(1, 1, Service.NONE, 1, List.of(CarKind.LOCOMOTIVE));
		train.phase = TrainPhase.ACCELERATING;
		return train;
	}

	private static double run(TrainState train, double length, int ticks) {
		double top = 0;
		for (int i = 0; i < ticks && train.phase != TrainPhase.ARRIVING; i++) {
			TrainMotion.tick(train, length, SETTINGS);
			top = Math.max(top, train.velocity);
		}
		return top;
	}

	@Test
	void reachesCruisingSpeed() {
		TrainState train = moving();
		for (int i = 0; i < 300; i++) {
			TrainMotion.tick(train, 2000, SETTINGS);
		}
		assertEquals(SETTINGS.maxSpeed(), train.velocity, 1e-9);
		assertEquals(TrainPhase.CRUISING, train.phase);
	}

	@Test
	void stopsExactlyAtTheEnd() {
		TrainState train = moving();
		run(train, 500, 5000);
		assertEquals(500, train.distance, 1e-9);
		assertEquals(0, train.velocity);
		assertEquals(TrainPhase.ARRIVING, train.phase);
	}

	@Test
	void neverPassesMaxDistance() {
		TrainState train = moving();
		train.maxDistance = 50;
		for (int i = 0; i < 2000; i++) {
			TrainMotion.tick(train, 200, SETTINGS);
			assertTrue(train.distance <= 50, "distance " + train.distance);
		}
		assertEquals(50, train.distance, 1e-9);
		assertEquals(TrainPhase.BRAKING, train.phase);
	}

	@Test
	void resumesWhenMaxDistanceGrows() {
		TrainState train = moving();
		train.maxDistance = 50;
		run(train, 200, 2000);
		train.maxDistance = Double.POSITIVE_INFINITY;
		run(train, 200, 5000);
		assertEquals(200, train.distance, 1e-9);
		assertEquals(TrainPhase.ARRIVING, train.phase);
	}

	@Test
	void shortRouteNeverReachesFullSpeed() {
		TrainState train = moving();
		double top = run(train, 20, 5000);
		assertTrue(top < SETTINGS.maxSpeed(), "top " + top);
		assertEquals(TrainPhase.ARRIVING, train.phase);
	}

	private static TrainState driven(int notch) {
		TrainState train = moving();
		train.driverNotch = notch;
		return train;
	}

	@Test
	void notchTwoCruisesAtHalfSpeed() {
		TrainState train = driven(2);
		for (int i = 0; i < 400; i++) {
			TrainMotion.tick(train, 5000, NO_SIGNAL, SETTINGS, true);
		}
		assertEquals(SETTINGS.maxSpeed() / 2, train.velocity, 1e-9);
		assertEquals(TrainPhase.CRUISING, train.phase);
	}

	@Test
	void notchZeroStopsTheTrainOnTheTrack() {
		TrainState train = driven(4);
		for (int i = 0; i < 200; i++) {
			TrainMotion.tick(train, 5000, NO_SIGNAL, SETTINGS, true);
		}
		train.driverNotch = 0;
		for (int i = 0; i < 400; i++) {
			TrainMotion.tick(train, 5000, NO_SIGNAL, SETTINGS, true);
		}
		assertEquals(0, train.velocity, 1e-9);
		assertTrue(train.distance < 5000);
		assertTrue(train.phase != TrainPhase.ARRIVING);
	}

	@Test
	void driverCannotPassAStop() {
		TrainState train = driven(4);
		train.maxDistance = 50;
		for (int i = 0; i < 1000; i++) {
			TrainMotion.tick(train, 5000, NO_SIGNAL, SETTINGS, true);
			assertTrue(train.distance <= 50, "distance " + train.distance);
		}
	}

	@Test
	void notchIsIgnoredWhenNotDriven() {
		TrainState train = driven(0);
		for (int i = 0; i < 300; i++) {
			TrainMotion.tick(train, 5000, NO_SIGNAL, SETTINGS, false);
		}
		assertEquals(SETTINGS.maxSpeed(), train.velocity, 1e-9);
	}
}
