package io.github.suhass3106.civilizations.sim.world;

public final class IntPair {
	private IntPair() {
	}

	public static long key(int first, int second) {
		return ((long) first << 32) | (second & 0xFFFFFFFFL);
	}
}
