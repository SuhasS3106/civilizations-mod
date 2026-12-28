package io.github.suhass3106.civilizations.client.craft;

public final class SignalNoise {
	public static final double QUIET_ABOVE = 0.5;

	private SignalNoise() {
	}

	public static float strength(double signal) {
		if (signal >= QUIET_ABOVE) {
			return 0.0F;
		}
		return (float) Math.clamp((QUIET_ABOVE - signal) / QUIET_ABOVE, 0.0, 1.0);
	}
}
