package io.github.suhass3106.civilizations.sim.growth;

public enum Need {
	FOOD(false),
	BEDS(false),
	STORAGE(false),
	KNOWLEDGE(true),
	SOLDIERS(true),
	HORSES(true),
	SIEGE(true),
	WANTED_BUILDING(true);

	public final boolean fromTheKing;

	Need(boolean fromTheKing) {
		this.fromTheKing = fromTheKing;
	}
}
