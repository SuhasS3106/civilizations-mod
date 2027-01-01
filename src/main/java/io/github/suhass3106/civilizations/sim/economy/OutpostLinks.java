package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import java.util.List;
import java.util.Optional;

public final class OutpostLinks {
	private OutpostLinks() {
	}

	public static void refresh(CivWorldState state) {
		for (Village village : state.villages) {
			if (village.parentId != null && Claims.holdsItsLand(state, village)) {
				Villages.byId(state, village.parentId).ifPresent(parent -> connect(state, village, parent));
			}
		}
		refreshRail(state);
		state.links.removeIf(link -> Villages.byId(state, link.fromVillageId).isEmpty()
			|| Villages.byId(state, link.toVillageId).isEmpty());
	}

	public static boolean trainsCarry(CivWorldState state, int from, int to) {
		return state.rail.trains.stream().anyMatch(train -> train.count(CarKind.WAGON) > 0
			&& train.service.stops().containsAll(List.of(from, to))) && RailPaths.reachable(state.rail, from, to);
	}

	private static void connect(CivWorldState state, Village outpost, Village parent) {
		List<Link> roads = state.links.stream()
			.filter(link -> link.kind == LinkKind.ROAD && link.fromVillageId == outpost.id)
			.toList();
		if (roads.stream().anyMatch(link -> link.toVillageId == parent.id)) {
			return;
		}
		Link opened = new Link(outpost.id, parent.id, LinkKind.ROAD, LinkState.WORKING,
			(int) Math.round(outpost.centre.horizontalDistance(parent.centre)));
		roads.forEach(old -> opened.shipments.addAll(old.shipments));
		state.links.removeAll(roads);
		state.links.add(opened);
	}

	private static void refreshRail(CivWorldState state) {
		List<Link> open = state.rail.edges.stream()
			.filter(line -> line.kind == EdgeKind.MAIN && line.status == EdgeStatus.ACTIVE)
			.flatMap(line -> railLink(state, line).stream()).toList();
		state.links.removeIf(link -> link.kind == LinkKind.RAIL
			&& open.stream().noneMatch(line -> joinsTheSamePlaces(line, link)));
		for (Link line : open) {
			if (state.links.stream().noneMatch(link -> link.kind == LinkKind.RAIL && joinsTheSamePlaces(line, link))) {
				state.links.add(line);
			}
		}
	}

	private static Optional<Link> railLink(CivWorldState state, RailEdge line) {
		Optional<Village> from = stationAt(state, line.fromNode);
		Optional<Village> to = stationAt(state, line.toNode);
		if (from.isEmpty() || to.isEmpty() || from.get() == to.get()) {
			return Optional.empty();
		}
		boolean startsAtAnOutpost = from.get().kind == VillageKind.OUTPOST;
		return Optional.of(new Link(startsAtAnOutpost ? from.get().id : to.get().id,
			startsAtAnOutpost ? to.get().id : from.get().id, LinkKind.RAIL, LinkState.WORKING,
			(int) Math.round(line.length())));
	}

	private static Optional<Village> stationAt(CivWorldState state, int node) {
		return state.rail.node(node).filter(at -> at.stationBuildingId() != RailNode.NO_STATION)
			.flatMap(at -> Villages.byId(state, at.villageId()));
	}

	private static boolean joinsTheSamePlaces(Link one, Link other) {
		return one.fromVillageId == other.fromVillageId && one.toVillageId == other.toVillageId
			|| one.fromVillageId == other.toVillageId && one.toVillageId == other.fromVillageId;
	}
}
