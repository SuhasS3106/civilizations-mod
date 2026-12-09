package io.github.suhass3106.civilizations.village;

public final class ReputationRules {
	private static final int SURFACE_DEPTH = 3;

	private ReputationRules() {
	}

	public static boolean isSurface(int y, int surfaceY) {
		return y >= surfaceY - SURFACE_DEPTH;
	}
}
