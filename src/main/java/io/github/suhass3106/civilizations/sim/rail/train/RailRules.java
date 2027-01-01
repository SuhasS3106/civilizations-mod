package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

public final class RailRules {
	private RailRules() {
	}

	public static List<RailEdge> tracks(RailNetwork network, int nodeId) {
		return network.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && e.status == EdgeStatus.ACTIVE && e.fromNode == nodeId)
			.sorted(Comparator.comparingInt(e -> e.id))
			.toList();
	}

	public static Optional<RailEdge> farThroat(RailNetwork network, RailEdge near) {
		if (near.stationBuildingId == RailEdge.NONE || near.platformTrack == RailEdge.NONE) {
			return Optional.empty();
		}
		return network.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && e.status == EdgeStatus.ACTIVE && e.id != near.id
				&& e.stationVillageId == near.stationVillageId && e.stationBuildingId == near.stationBuildingId
				&& e.platformTrack == near.platformTrack)
			.min(Comparator.comparingInt(e -> e.id));
	}

	public static Optional<RailEdge> freePlatform(RailNetwork network, int nodeId) {
		return freeTracks(network, nodeId).filter(track -> !track.passing).findFirst();
	}

	public static Optional<RailEdge> freeTrackToPass(RailNetwork network, int nodeId) {
		return freeTracks(network, nodeId).filter(track -> track.passing).findFirst()
			.or(() -> freePlatform(network, nodeId));
	}

	private static Stream<RailEdge> freeTracks(RailNetwork network, int nodeId) {
		return tracks(network, nodeId).stream().filter(track -> isFree(network, track));
	}

	public static boolean isFree(RailNetwork network, RailEdge near) {
		return !network.isHeld(near.id) && farThroat(network, near).map(far -> !network.isHeld(far.id)).orElse(true);
	}

	public static boolean isFreeFor(RailNetwork network, RailEdge near, int trainId) {
		return network.isFreeFor(near.id, trainId)
			&& farThroat(network, near).map(far -> network.isFreeFor(far.id, trainId)).orElse(true);
	}

	public static void holdIfAbsent(RailNetwork network, RailEdge near, int trainId) {
		network.holdIfFree(near, trainId);
		farThroat(network, near).ifPresent(far -> network.holdIfFree(far, trainId));
	}

	public static void hold(RailNetwork network, RailEdge near, int trainId) {
		network.hold(near, trainId);
		farThroat(network, near).ifPresent(far -> network.hold(far, trainId));
	}

	public static double platformLength(RailEdge throat) {
		return throat.segments.size() < 2 ? throat.length()
			: new RailSpline(List.of(throat.segments.get(throat.segments.size() - 1))).length();
	}

	public static boolean canDrive(CivWorldState state, TrainState train, UUID player) {
		return train.troops.isEmpty() && state.kingdoms.stream()
			.filter(k -> k.villageIds.contains(train.villageId))
			.anyMatch(k -> Rights.has(state, k.id, new PlayerRef(player), Right.TRAINS));
	}

	public static boolean stationBusy(RailNetwork network, int villageId, int buildingId) {
		return network.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && e.stationVillageId == villageId && e.stationBuildingId == buildingId)
			.anyMatch(e -> network.isHeld(e.id)
				|| network.trains.stream().anyMatch(t -> t.platformEdgeId == e.id));
	}
}
