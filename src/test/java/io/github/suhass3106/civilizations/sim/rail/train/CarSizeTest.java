package io.github.suhass3106.civilizations.sim.rail.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import io.github.suhass3106.civilizations.sim.rail.plan.RailSplineFitter;
import java.util.List;
import org.junit.jupiter.api.Test;

class CarSizeTest {
	private static final double TUNNEL_LIMIT = RailColumns.HALF_WIDTH - 0.1;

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
		TrainState train = new TrainState(1, 1, Service.NONE, 1, List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.WAGON));
		assertEquals(37.95, train.length(), 1e-9);
	}

	@Test
	void carCentresFollowTheLengths() {
		TrainState train = new TrainState(1, 1, Service.NONE, 1, List.of(CarKind.LOCOMOTIVE, CarKind.COACH, CarKind.WAGON));
		train.distance = 100;
		assertEquals(100 - 8.475, train.carCentre(0), 1e-9);
		assertEquals(100 - 22.95, train.carCentre(1), 1e-9);
		assertEquals(100 - 33.45, train.carCentre(2), 1e-9);
	}
}
