package io.github.suhass3106.civilizations.sim.construction;

public record Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage, int staff) {
	public static final Effects NONE = new Effects(0, 0, 0, 0, false, 0, 0);

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, 0);
	}
}
