package io.github.suhass3106.civilizations.sim;

public final class Time {
	public static final long DAY = 24_000;
	public static final int SECOND = 20;

	private Time() {
	}

	public static long day(long tick) {
		return tick / DAY;
	}
}
