package io.github.suhass3106.civilizations.sim.rail;

public enum EdgeStatus {
	PLANNING,
	BUILDING,
	BLOCKED,
	ACTIVE,
	ABANDONED,
	FAILED,
	QUOTED;

	public boolean isLaid() {
		return this != PLANNING && this != QUOTED && this != FAILED;
	}

	public boolean isDead() {
		return this == FAILED || this == ABANDONED;
	}
}
