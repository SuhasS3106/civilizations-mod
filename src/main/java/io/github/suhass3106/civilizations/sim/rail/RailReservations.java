package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Set;

public final class RailReservations {
	private RailReservations() {
	}

	public static boolean blocked(RailNetwork network, Set<Pos> footprint, int villageId, int buildingId) {
		return network.reservedByNode.entrySet().stream()
			.filter(entry -> !ownedBy(network, entry.getKey(), villageId, buildingId))
			.anyMatch(entry -> footprint.stream().anyMatch(p -> entry.getValue().contains(new Pos(p.x(), 0, p.z()))));
	}

	private static boolean ownedBy(RailNetwork network, int nodeId, int villageId, int buildingId) {
		return network.node(nodeId)
			.filter(n -> n.villageId() == villageId && n.stationBuildingId() == buildingId
				&& buildingId != RailNode.NO_STATION)
			.isPresent();
	}
}
