package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.plan.RailSplineFitter;
import java.util.List;
import org.junit.jupiter.api.Test;

class CarSizeTest {
	private static final double TUNNEL_LIMIT = 1.4;

	@Test
	void everyKindClearsATunnelAtMinRadius() {
		for (CarKind kind : CarKind.values()) {
			double a = kind.length() / 2;
			double w = kind.halfWheelbase();
			double thrown = Math.max(w * w, a * a - w * w) / (2 * RailSplineFitter.MIN_RADIUS);
			assertTrue(CarKind.HALF_WIDTH + thrown <= TUNNEL_LIMIT, kind + " sweeps " + (CarKind.HALF_WIDTH + thrown));
		}
	}

	@Test
	void lengthIsTheSumOfTheCars() {
		TrainState train = new TrainState(1, 1, 1, 1, List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.WAGON));
		assertEquals(25.3, train.length(), 1e-9);
	}

	@Test
	void carCentresFollowTheLengths() {
		TrainState train = new TrainState(1, 1, 1, 1, List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.WAGON));
		train.distance = 100;
		assertEquals(100 - 5.65, train.carCentre(0), 1e-9);
		assertEquals(100 - 15.3, train.carCentre(1), 1e-9);
		assertEquals(100 - 22.3, train.carCentre(2), 1e-9);
	}
}
