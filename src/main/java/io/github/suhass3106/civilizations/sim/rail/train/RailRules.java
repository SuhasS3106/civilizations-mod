package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class RailRules {
	private RailRules() {
	}

	public static List<RailEdge> platformEdges(RailNetwork network, int nodeId) {
		return network.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && e.status == EdgeStatus.ACTIVE && e.fromNode == nodeId)
			.sorted(Comparator.comparingInt(e -> e.id))
			.toList();
	}

	public static int platforms(RailNetwork network, int nodeId) {
		return platformEdges(network, nodeId).size();
	}

	public static Optional<RailEdge> freePlatform(RailNetwork network, int nodeId) {
		return platformEdges(network, nodeId).stream().filter(e -> !network.edgeHolder.containsKey(e.id)).findFirst();
	}

	public static int maxTrains(RailNetwork network, RailEdge main) {
		return platforms(network, main.fromNode) + platforms(network, main.toNode) - 1;
	}

	public static boolean stationBusy(RailNetwork network, int villageId, int buildingId) {
		return network.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && e.stationVillageId == villageId && e.stationBuildingId == buildingId)
			.anyMatch(e -> network.edgeHolder.containsKey(e.id)
				|| network.trains.stream().anyMatch(t -> t.platformEdgeId == e.id));
	}
}
