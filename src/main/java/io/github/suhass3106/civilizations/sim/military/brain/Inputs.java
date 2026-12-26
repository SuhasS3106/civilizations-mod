package io.github.suhass3106.civilizations.sim.military.brain;

import io.github.suhass3106.civilizations.sim.military.mind.Senses;

public final class Inputs {
	private Inputs() {
	}

	public static float[] of(Senses senses, BrainLevel level) {
		double[] all = senses.inputs();
		float[] inputs = new float[BrainLevel.INPUTS];
		for (int i = 0; i < inputs.length; i++) {
			if (level.sees(i) && !Double.isNaN(all[i])) {
				inputs[i] = (float) Math.clamp(all[i], -1, 1);
			}
		}
		return inputs;
	}
}
