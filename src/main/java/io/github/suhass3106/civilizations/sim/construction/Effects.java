package io.github.suhass3106.civilizations.sim.construction;

public record Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage) {
	public static final Effects NONE = new Effects(0, 0, 0, 0, false, 0);
}
