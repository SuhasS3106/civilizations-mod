package io.github.suhass3106.civilizations.client.hud;

public final class SlidingTop {
	static final long SETTLE_MILLIS = 120;
	private static final double CLOSE_ENOUGH = 0.5;

	private double top;
	private long movedAt = -1;

	public int towards(int target, long now) {
		if (movedAt < 0) {
			top = target;
		} else {
			top += (target - top) * Math.min(1.0, (double) (now - movedAt) / SETTLE_MILLIS);
		}
		if (Math.abs(target - top) < CLOSE_ENOUGH) {
			top = target;
		}
		movedAt = now;
		return (int) Math.round(top);
	}
}
