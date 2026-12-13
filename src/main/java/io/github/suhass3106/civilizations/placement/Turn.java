package io.github.suhass3106.civilizations.placement;

public final class Turn {
	private Turn() {
	}

	public static int apply(int rotation, boolean counterClockwise) {
		return (rotation + (counterClockwise ? 3 : 1)) % 4;
	}
}
