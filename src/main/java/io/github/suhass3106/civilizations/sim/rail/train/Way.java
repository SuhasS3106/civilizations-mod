package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.List;

public record Way(double end, double signal, List<SlowPart> slowParts) {
	public record SlowPart(double from, double to, double speed) {
	}

	public static Way to(double end) {
		return new Way(end, Double.POSITIVE_INFINITY, List.of());
	}

	double speedAt(double front, double rear, double velocity, RailSettings settings) {
		double toStop = TrainMotion.brakingDistance(velocity, settings);
		return slowParts.stream().filter(part -> part.to > rear)
			.filter(part -> part.from - front <= Math.max(0, toStop - TrainMotion.brakingDistance(part.speed, settings)))
			.mapToDouble(SlowPart::speed).min().orElse(Double.POSITIVE_INFINITY);
	}
}
