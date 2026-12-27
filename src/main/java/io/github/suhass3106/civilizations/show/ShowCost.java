package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.military.bench.TickSections;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

public final class ShowCost {
	private static final int KEPT = 600;
	private static final int MIDDLE = 50;
	private static final int HIGH = 95;
	private static final int HIGHEST = 100;

	private final Deque<Long> steps = new ArrayDeque<>();

	void add(long nanoseconds) {
		steps.addLast(nanoseconds);
		if (steps.size() > KEPT) {
			steps.removeFirst();
		}
	}

	public void clear() {
		steps.clear();
	}

	public String report() {
		if (steps.isEmpty()) {
			return "structure shows: no steps";
		}
		long[] all = steps.stream().mapToLong(Long::longValue).toArray();
		return String.format(Locale.ROOT, "structure shows: %d steps, one each second, p50=%.3f ms, p95=%.3f ms, max=%.3f ms",
			all.length, TickSections.percentile(all, MIDDLE), TickSections.percentile(all, HIGH),
			TickSections.percentile(all, HIGHEST));
	}
}
