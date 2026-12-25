package io.github.suhass3106.civilizations.sim.military.air;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class Runway {
	public enum Use {
		LAND,
		TAKE_OFF
	}

	public record Request(int craftId, Use use, double range, long tick) {
	}

	private static final Comparator<Request> FIRST = Comparator.comparing(Request::use)
		.thenComparingDouble(request -> request.use() == Use.LAND ? request.range() : 0)
		.thenComparingLong(Request::tick)
		.thenComparingInt(Request::craftId);

	private Runway() {
	}

	public static Optional<Request> next(List<Request> waiting, boolean damaged) {
		return damaged ? Optional.empty() : waiting.stream().min(FIRST);
	}
}
