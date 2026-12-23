package io.github.suhass3106.civilizations.client.hud;

public final class RollingCount {
	static final long ROLL_MILLIS = 700;
	static final long CHANGE_MILLIS = 2200;

	private boolean started;
	private long from;
	private long target;
	private long changedAt;
	private long change;

	public void set(long value, long now) {
		if (!started) {
			started = true;
			from = value;
			target = value;
			return;
		}
		if (value == target) {
			return;
		}
		long shown = shown(now);
		change = value - target + change(now);
		from = shown;
		target = value;
		changedAt = now;
	}

	public long shown(long now) {
		if (change == 0 || now - changedAt >= ROLL_MILLIS) {
			return target;
		}
		double left = 1 - Math.max(0, now - changedAt) / (double) ROLL_MILLIS;
		return Math.round(target - (target - from) * left * left * left);
	}

	public long change(long now) {
		return change != 0 && now - changedAt < CHANGE_MILLIS ? change : 0;
	}

	public float changeProgress(long now) {
		return Math.clamp((now - changedAt) / (float) CHANGE_MILLIS, 0f, 1f);
	}

	public void reset() {
		started = false;
		change = 0;
	}
}
