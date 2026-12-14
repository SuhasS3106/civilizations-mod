package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailSettings;

public final class TrainMotion {
	private static final double EPSILON = 1e-9;

	private TrainMotion() {
	}

	public static void tick(TrainState train, double routeLength, RailSettings settings) {
		double stop = Math.min(routeLength, train.maxDistance);
		double gap = stop - train.distance;
		double braking = train.velocity * train.velocity / (2 * settings.deceleration());
		if (gap <= braking + train.velocity) {
			train.phase = TrainPhase.BRAKING;
			train.velocity = Math.max(0, train.velocity - settings.deceleration());
		} else if (train.velocity < settings.maxSpeed()) {
			train.phase = TrainPhase.ACCELERATING;
			train.velocity = Math.min(settings.maxSpeed(), train.velocity + settings.acceleration());
		} else {
			train.phase = TrainPhase.CRUISING;
		}
		train.distance = Math.min(stop, train.distance + train.velocity);
		if (stop - train.distance <= EPSILON) {
			train.distance = stop;
			train.velocity = 0;
			if (routeLength <= train.maxDistance) {
				train.phase = TrainPhase.ARRIVING;
				train.phaseTicks = 0;
			}
		}
	}
}
