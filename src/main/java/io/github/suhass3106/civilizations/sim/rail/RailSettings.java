package io.github.suhass3106.civilizations.sim.rail;

public record RailSettings(int maxRouteLength, int maxSearchNodes, long coinsPerBlock, long coinsPerEarthworkBlock,
	long coinsPerBridgeBlock, double labourPerBlock, int buildersPerEdge, int maxPierHeight, double maxSpeed,
	double acceleration, double deceleration, int dwellTicks, int bellTicks, int itemsPerDwellTick, long wagonItems,
	long wagonFood, int coachSeats, int cantileverMinLength, long coinsPerCantileverBlock,
	int maxSidingLength, int vehiclesPerWagon, int troopCars, DealSettings deals) {
	public static RailSettings defaults() {
		return new RailSettings(4096, 200000, 2, 1, 4, 4.0, 2, 24, 0.8, 0.004, 0.008, 100, 40, 16, 256, 64, 8, 16, 4,
			200, 1, 24, DealSettings.defaults());
	}
}
