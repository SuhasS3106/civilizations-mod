package io.github.suhass3106.civilizations.sim.military.air;

public enum Manoeuvre {
	WAIT,
	TAKE_OFF,
	CLIMB,
	CRUISE,
	ATTACK_RUN,
	TURN_AWAY,
	RETURN,
	APPROACH,
	LAND;

	public boolean usesTheRunway() {
		return this == TAKE_OFF || this == APPROACH || this == LAND;
	}

	public boolean goesOut() {
		return this == CLIMB || this == CRUISE || this == ATTACK_RUN || this == TURN_AWAY;
	}

	public boolean comesBack() {
		return this == RETURN || this == APPROACH || this == LAND;
	}

	public boolean flies() {
		return this != WAIT && this != TAKE_OFF;
	}
}
