package io.github.suhass3106.civilizations.sim.construction;

import java.util.Objects;
import java.util.TreeMap;

public final class Stockpile {
	private final TreeMap<String, Long> counts = new TreeMap<>();
	private long capacity;

	public Stockpile(long capacity) {
		this.capacity = capacity;
	}

	public Stockpile copy() {
		Stockpile s = new Stockpile(capacity);
		s.counts.putAll(counts);
		return s;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Stockpile s && capacity == s.capacity && counts.equals(s.counts);
	}

	@Override
	public int hashCode() {
		return Objects.hash(capacity, counts);
	}
}
