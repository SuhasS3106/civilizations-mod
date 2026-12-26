package io.github.suhass3106.civilizations.sim.military.brain;

import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import java.util.Set;

public record Brain(BrainLevel level, Network network) {
	public static final int OUTPUTS = ActionKind.values().length;

	public ActionKind choose(Senses senses, Set<ActionKind> permitted) {
		float[] out = new float[OUTPUTS];
		network.run(Inputs.of(senses, level), out);
		ActionKind best = null;
		for (ActionKind kind : permitted) {
			if (!Float.isNaN(out[kind.ordinal()]) && (best == null || out[kind.ordinal()] > out[best.ordinal()])) {
				best = kind;
			}
		}
		return best == null ? ActionKind.HOLD : best;
	}
}
