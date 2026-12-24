package io.github.suhass3106.civilizations.military;

public final class PathBudget {
	public static final int SEARCHES_EACH_TICK = 8;

	private long tick = Long.MIN_VALUE;
	private int used;

	public boolean take(long now) {
		if (now != tick) {
			tick = now;
			used = 0;
		}
		if (used >= SEARCHES_EACH_TICK) {
			return false;
		}
		used++;
		return true;
	}
}
