package io.github.suhass3106.civilizations.sim;

public enum Job {
	BUILDER,
	FARMER,
	TRADER,
	IDLE,
	STAFF,
	GUARD,
	CAMP_WORKER,
	SOLDIER,
	GUNSMITH;

	public boolean canBeChosen() {
		return this != SOLDIER;
	}
}
