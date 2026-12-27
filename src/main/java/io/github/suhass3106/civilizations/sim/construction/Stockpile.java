package io.github.suhass3106.civilizations.sim.construction;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class Stockpile {
	private final TreeMap<String, Long> counts = new TreeMap<>();
	private long capacity;

	public Stockpile(long capacity) {
		this.capacity = capacity;
	}

	public static Stockpile restore(long capacity, Map<String, Long> counts) {
		Stockpile s = new Stockpile(capacity);
		s.counts.putAll(counts);
		return s;
	}

	public Map<String, Long> counts() {
		return Map.copyOf(counts);
	}

	public long capacity() {
		return capacity;
	}

	public void setCapacity(long capacity) {
		boolean shrinks = capacity < this.capacity;
		this.capacity = Math.max(0, capacity);
		long excess = shrinks ? total() - this.capacity : 0;
		while (excess > 0) {
			Map.Entry<String, Long> last = counts.lastEntry();
			long cut = Math.min(excess, last.getValue());
			if (cut == last.getValue()) {
				counts.remove(last.getKey());
			} else {
				counts.put(last.getKey(), last.getValue() - cut);
			}
			excess -= cut;
		}
	}

	public long count(String item) {
		return counts.getOrDefault(item, 0L);
	}

	public long total() {
		return counts.values().stream().mapToLong(Long::longValue).sum();
	}

	public long room() {
		return Math.max(0, capacity - total());
	}

	public long add(String item, long amount) {
		if (amount <= 0) {
			return 0;
		}
		long stored = Math.min(amount, room());
		if (stored > 0) {
			counts.merge(item, stored, Long::sum);
		}
		return amount - stored;
	}

	public void giveBack(String item, long amount) {
		if (amount > 0) {
			counts.merge(item, amount, Long::sum);
		}
	}

	public long remove(String item, long amount) {
		long have = counts.getOrDefault(item, 0L);
		long removed = Math.max(0, Math.min(have, amount));
		if (removed == have) {
			counts.remove(item);
		} else {
			counts.put(item, have - removed);
		}
		return removed;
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
