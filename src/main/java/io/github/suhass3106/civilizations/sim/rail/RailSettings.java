package io.github.suhass3106.civilizations.sim.rail;

public record RailSettings(int maxRouteLength, int maxSearchNodes, long coinsPerBlock, long coinsPerEarthworkBlock,
	long coinsPerBridgeBlock, double labourPerBlock, int buildersPerEdge, int maxPierHeight) {
	public static RailSettings defaults() {
		return new RailSettings(4096, 200000, 2, 1, 4, 4.0, 2, 24);
	}
}
