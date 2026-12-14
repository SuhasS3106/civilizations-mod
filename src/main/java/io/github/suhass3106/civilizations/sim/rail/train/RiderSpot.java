package io.github.suhass3106.civilizations.sim.rail.train;

public record RiderSpot(int trainId, int carIndex, double localX, double localZ, RiderMode mode, int seat) {
	public static final int NO_SEAT = -1;

	public RiderSpot at(int carIndex, double localX, double localZ) {
		return new RiderSpot(trainId, carIndex, localX, localZ, mode, seat);
	}

	public RiderSpot as(RiderMode mode, int seat) {
		return new RiderSpot(trainId, carIndex, localX, localZ, mode, seat);
	}
}
