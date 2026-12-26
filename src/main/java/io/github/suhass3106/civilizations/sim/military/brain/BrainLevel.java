package io.github.suhass3106.civilizations.sim.military.brain;

import java.util.stream.IntStream;

public enum BrainLevel {
	MILITIA(20, 1, false, false, false, 24, 24),
	DRILLED(10, 3, true, false, false, 50, 50, 50),
	VETERAN(10, 3, true, true, false, 80, 80, 80),
	PROFESSIONAL(5, 3, true, true, true, 128, 128, 128);

	public static final int INPUTS = 48;
	private static final int FIRST_FOE = 15;
	private static final int INPUTS_OF_A_FOE = 6;
	private static final int FIRST_FRIEND = 33;
	private static final int FIRST_GROUND = 39;
	private static final int REQUEST = 47;

	private final int decisionTicks;
	private final int foes;
	private final boolean friends;
	private final boolean ground;
	private final boolean requests;
	private final int[] hidden;

	BrainLevel(int decisionTicks, int foes, boolean friends, boolean ground, boolean requests, int... hidden) {
		this.decisionTicks = decisionTicks;
		this.foes = foes;
		this.friends = friends;
		this.ground = ground;
		this.requests = requests;
		this.hidden = hidden;
	}

	public int decisionTicks() {
		return decisionTicks;
	}

	public boolean knowsTheGround() {
		return ground;
	}

	public boolean sees(int input) {
		if (input < FIRST_FRIEND) {
			return input < FIRST_FOE + foes * INPUTS_OF_A_FOE;
		}
		if (input < FIRST_GROUND) {
			return friends;
		}
		return input < REQUEST ? ground : requests;
	}

	public int[] layers(int outputs) {
		return IntStream.concat(IntStream.concat(IntStream.of(INPUTS), IntStream.of(hidden)), IntStream.of(outputs))
			.toArray();
	}
}
