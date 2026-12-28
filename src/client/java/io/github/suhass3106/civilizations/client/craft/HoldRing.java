package io.github.suhass3106.civilizations.client.craft;

public final class HoldRing {
	public static final int FULL_TICKS = 20;

	private HoldRing() {
	}

	public static float share(int ticks) {
		if (ticks <= 0) {
			return 0.0F;
		}
		return Math.min(1.0F, ticks / (float) FULL_TICKS);
	}
}
