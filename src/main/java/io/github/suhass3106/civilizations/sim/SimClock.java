package io.github.suhass3106.civilizations.sim;

import java.util.Objects;

public final class SimClock {
	private long offset;
	private long lastWorld;
	private boolean started;
	private boolean paused;
	private Long firstSimTime;

	public SimClock() {
	}

	public SimClock(long offset, long lastWorld, boolean started, boolean paused) {
		this.offset = offset;
		this.lastWorld = lastWorld;
		this.started = started;
		this.paused = paused;
	}

	public static SimClock startingAt(long simTime) {
		SimClock clock = new SimClock();
		clock.firstSimTime = simTime;
		return clock;
	}

	public long offset() {
		return offset;
	}

	public long lastWorld() {
		return lastWorld;
	}

	public boolean started() {
		return started;
	}

	public boolean paused() {
		return paused;
	}

	public long simTime(long world) {
		if (!started) {
			lastWorld = world;
			started = true;
			if (firstSimTime != null) {
				offset = firstSimTime - world;
				firstSimTime = null;
			}
		}
		long delta = world - lastWorld;
		if (delta < 0 || paused) {
			offset -= delta;
		}
		lastWorld = world;
		return world + offset;
	}

	public void advance(long ticks) {
		if (ticks < 0) {
			throw new IllegalArgumentException("negative ticks: " + ticks);
		}
		offset += ticks;
	}

	public void pause() {
		paused = true;
	}

	public void resume() {
		paused = false;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof SimClock c
			&& offset == c.offset
			&& lastWorld == c.lastWorld
			&& started == c.started
			&& paused == c.paused;
	}

	@Override
	public int hashCode() {
		return Objects.hash(offset, lastWorld, started, paused);
	}
}
