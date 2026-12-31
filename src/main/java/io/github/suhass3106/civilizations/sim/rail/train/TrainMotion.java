package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailSettings;

public final class TrainMotion {
	public static final int MAX_NOTCH = 4;
	private static final double EPSILON = 1e-9;

	private TrainMotion() {
	}

	public static void tick(TrainState train, double routeLength, RailSettings settings) {
		tick(train, routeLength, Double.POSITIVE_INFINITY, settings, false);
	}

	public static double brakingDistance(double velocity, RailSettings settings) {
		return velocity * velocity / (2 * settings.deceleration()) + velocity;
	}

	public static void tick(TrainState train, double routeLength, double signal, RailSettings settings, boolean driven) {
		double top = driven && train.driverNotch >= 0
			? settings.maxSpeed() * train.driverNotch / MAX_NOTCH
			: settings.maxSpeed();
		double limit = Math.min(signal, train.maxDistance);
		double stop = Math.min(routeLength, limit);
		double gap = stop - train.distance;
		if (gap <= brakingDistance(train.velocity, settings) || train.velocity > top + EPSILON) {
			train.phase = TrainPhase.BRAKING;
			train.velocity = Math.max(0, train.velocity - settings.deceleration());
		} else if (train.velocity < top) {
			train.phase = TrainPhase.ACCELERATING;
			train.velocity = Math.min(top, train.velocity + settings.acceleration());
		} else {
			train.phase = train.velocity > 0 ? TrainPhase.CRUISING : TrainPhase.BRAKING;
		}
		train.distance = Math.min(stop, train.distance + train.velocity);
		if (stop - train.distance <= EPSILON) {
			train.distance = stop;
			train.velocity = 0;
			if (routeLength <= limit) {
				train.phase = TrainPhase.ARRIVING;
				train.phaseTicks = 0;
			}
		}
	}
}
