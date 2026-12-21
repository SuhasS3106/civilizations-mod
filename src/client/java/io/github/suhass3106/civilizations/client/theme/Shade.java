package io.github.suhass3106.civilizations.client.theme;

public final class Shade {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int BLACK = 0xFF000000;

	private Shade() {
	}

	public static int mix(int base, int other, float amount) {
		float t = Math.clamp(amount, 0f, 1f);
		int red = channel(base, other, t, 16);
		int green = channel(base, other, t, 8);
		int blue = channel(base, other, t, 0);
		return (base & 0xFF000000) | red << 16 | green << 8 | blue;
	}

	public static int lighten(int colour, float amount) {
		return mix(colour, WHITE, amount);
	}

	public static int darken(int colour, float amount) {
		return mix(colour, BLACK, amount);
	}

	private static int channel(int base, int other, float t, int shift) {
		int from = base >> shift & 0xFF;
		int to = other >> shift & 0xFF;
		return Math.round(from + (to - from) * t);
	}
}
