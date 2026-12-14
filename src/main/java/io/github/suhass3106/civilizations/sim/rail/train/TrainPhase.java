package io.github.suhass3106.civilizations.sim.rail.train;

public enum TrainPhase {
	DOCKED,
	DEPARTING,
	ACCELERATING,
	CRUISING,
	BRAKING,
	ARRIVING;

	public boolean moving() {
		return this == ACCELERATING || this == CRUISING || this == BRAKING;
	}
}
