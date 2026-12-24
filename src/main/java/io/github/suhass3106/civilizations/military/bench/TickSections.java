package io.github.suhass3106.civilizations.military.bench;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;

public final class TickSections {
	public enum Section {
		MOVEMENT, THINKING, HITS, ARROWS, BLASTS
	}

	private static final double NANOSECONDS_PER_MILLISECOND = 1_000_000.0;

	private final LongSupplier clock;
	private final List<long[]> ticks = new ArrayList<>();
	private long[] now = new long[Section.values().length];

	public TickSections(LongSupplier clock) {
		this.clock = clock;
	}

	public void time(Section section, Runnable work) {
		long start = clock.getAsLong();
		work.run();
		now[section.ordinal()] += clock.getAsLong() - start;
	}

	public void endTick() {
		ticks.add(now);
		now = new long[Section.values().length];
	}

	public void clear() {
		ticks.clear();
	}

	public double current(Set<Section> sections) {
		return sum(now, sections) / NANOSECONDS_PER_MILLISECOND;
	}

	public double percentile(Set<Section> sections, int percent) {
		return percentile(ticks.stream().mapToLong(tick -> sum(tick, sections)).toArray(), percent);
	}

	private static long sum(long[] tick, Set<Section> sections) {
		return sections.stream().mapToLong(section -> tick[section.ordinal()]).sum();
	}

	public static double percentile(long[] nanoseconds, int percent) {
		long[] sorted = nanoseconds.clone();
		Arrays.sort(sorted);
		int index = Math.clamp((int) Math.ceil(percent / 100.0 * sorted.length) - 1, 0, sorted.length - 1);
		return sorted[index] / NANOSECONDS_PER_MILLISECOND;
	}
}
