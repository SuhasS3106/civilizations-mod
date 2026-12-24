package io.github.suhass3106.civilizations.sim.military;

public enum Role {
	NONE,
	MEMBER,
	CAPTAIN,
	GENERAL,
	RULER;

	public boolean above(Role other) {
		return compareTo(other) > 0;
	}
}
