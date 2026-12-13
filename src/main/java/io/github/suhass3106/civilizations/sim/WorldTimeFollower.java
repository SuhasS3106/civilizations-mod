package io.github.suhass3106.civilizations.sim;

public final class WorldTimeFollower {
	private boolean started;
	private long value;
	private long lastClock;
	private long lastTick;

	public long follow(long clock, boolean clockAdvances, long serverTick) {
		if (!started) {
			started = true;
			value = clock;
		} else if (clockAdvances) {
			value += clock - lastClock;
		} else if (serverTick != lastTick) {
			value += 1;
		}
		lastClock = clock;
		lastTick = serverTick;
		return value;
	}
}
