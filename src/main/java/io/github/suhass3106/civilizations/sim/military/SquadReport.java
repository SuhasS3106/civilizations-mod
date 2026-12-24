package io.github.suhass3106.civilizations.sim.military;

public record SquadReport(State state, String reason) {
	public static final SquadReport IN_POSITION = new SquadReport(State.IN_POSITION, "");

	public enum State {
		MOVING,
		IN_POSITION,
		FIGHTING,
		RETREATING,
		DONE,
		CANNOT
	}

	public static SquadReport cannot(String reason) {
		return new SquadReport(State.CANNOT, reason);
	}
}
