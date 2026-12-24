package io.github.suhass3106.civilizations.sim.military.brain;

import java.util.stream.IntStream;

public enum BrainLevel {
	MILITIA(24, 24),
	DRILLED(50, 50, 50),
	VETERAN(80, 80, 80),
	PROFESSIONAL(128, 128, 128);

	public static final int INPUTS = 48;

	private final int[] hidden;

	BrainLevel(int... hidden) {
		this.hidden = hidden;
	}

	public int[] layers(int outputs) {
		return IntStream.concat(IntStream.concat(IntStream.of(INPUTS), IntStream.of(hidden)), IntStream.of(outputs))
			.toArray();
	}
}
