package io.github.suhass3106.civilizations.sim.rail;

public record DealSettings(int proposalDays, int hostileDays, int homeDays, long visitorFare, int visitorsPerStop,
	long crossingFee) {
	public static DealSettings defaults() {
		return new DealSettings(3, 3, 1, 1, 4, 200);
	}
}
