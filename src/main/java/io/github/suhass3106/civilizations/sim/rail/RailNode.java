package io.github.suhass3106.civilizations.sim.rail;

public record RailNode(int id, Vec3d position, CardinalDir outward, int villageId, int stationBuildingId) {
	public static final int NO_STATION = -1;

	public RailNode withoutStation() {
		return new RailNode(id, position, outward, villageId, NO_STATION);
	}
}
