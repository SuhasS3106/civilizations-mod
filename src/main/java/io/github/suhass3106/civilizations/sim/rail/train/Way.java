package io.github.suhass3106.civilizations.sim.rail.train;

import java.util.List;

public record Way(double end, double signal, List<SlowPart> slowParts) {
	public record SlowPart(double from, double to, double speed) {
	}

	public static Way to(double end) {
		return new Way(end, Double.POSITIVE_INFINITY, List.of());
	}

	double speedAt(double front, double rear, double deceleration) {
		return slowParts.stream().filter(part -> part.to > rear)
			.mapToDouble(part -> Math.sqrt(part.speed * part.speed + 2 * deceleration * Math.max(0, part.from - front)))
			.min().orElse(Double.POSITIVE_INFINITY);
	}
}
