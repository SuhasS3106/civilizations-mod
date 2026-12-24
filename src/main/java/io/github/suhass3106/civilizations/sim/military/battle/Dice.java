package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.SoldierId;

final class Dice {
	private static final long GOLDEN = 0x9E3779B97F4A7C15L;
	private static final double UNIT = 0x1.0p-53;

	private long state;

	Dice(long seed, long step, long who) {
		state = mix(mix(mix(seed) + step) + who);
	}

	static Dice of(long seed, long step, SoldierId id) {
		return new Dice(seed, step, (long) id.villageId() << 32 | id.citizenId() & 0xffffffffL);
	}

	static Dice ofCraft(long seed, long step, int craftId) {
		return new Dice(seed, step, -1L - craftId);
	}

	static long mix(long value) {
		long z = value + GOLDEN;
		z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
		z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
		return z ^ z >>> 31;
	}

	double roll() {
		state += GOLDEN;
		return (mix(state) >>> 11) * UNIT;
	}

	boolean chance(double chance) {
		return roll() < chance;
	}

	int index(int size) {
		return (int) (roll() * size);
	}
}
