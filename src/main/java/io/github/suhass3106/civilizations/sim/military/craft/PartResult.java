package io.github.suhass3106.civilizations.sim.military.craft;

public record PartResult(Outcome outcome, double healthLost) {
	public static final PartResult NOTHING = new PartResult(Outcome.NOTHING, 0);

	public enum Outcome {
		NOTHING,
		PROTECTED,
		DAMAGED,
		BROKEN,
		DESTROYED
	}
}
