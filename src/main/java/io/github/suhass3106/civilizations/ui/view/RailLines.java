package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.SidingOrders;
import io.github.suhass3106.civilizations.sim.rail.train.RailTraffic;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class RailLines {
	private RailLines() {
	}

	public static ViewPart.LinesPart of(CivWorldState state, int villageId, RailSettings settings) {
		Set<Integer> realm = realm(state, villageId);
		Map<Integer, String> names = state.villages.stream().collect(Collectors.toMap(v -> v.id, v -> v.name));
		List<ViewPart.LineRow> rows = state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status != EdgeStatus.ABANDONED
				&& (realm.contains(e.ownerVillageId) || RailDeals.isPartnerLine(state, e, villageId)))
			.sorted(Comparator.comparingInt(e -> e.id))
			.map(e -> row(state, e, names))
			.toList();
		List<ViewPart.StationRow> stations = state.villages.stream()
			.filter(v -> realm.contains(v.id))
			.sorted(Comparator.comparingInt(v -> v.id))
			.flatMap(v -> station(state, v.id, v.name).stream())
			.toList();
		Set<Integer> shown = rows.stream().flatMap(line -> line.trains().stream()).map(ViewPart.TrainRow::trainId)
			.collect(Collectors.toSet());
		List<ViewPart.TrainRow> withoutLine = state.rail.trains.stream()
			.filter(train -> realm.contains(train.villageId) && !shown.contains(train.id))
			.sorted(Comparator.comparingInt(train -> train.id))
			.map(train -> train(state, train, names))
			.toList();
		return new ViewPart.LinesPart(rows, stations, new ViewPart.RailTerms(settings.coinsPerBlock(),
			settings.maxRouteLength(), settings.wagonItems(), settings.coachSeats()), withoutLine,
			DealRows.abroad(state, villageId).stream().flatMap(v -> station(state, v.id, v.name).stream()).toList(),
			DealRows.of(state, villageId));
	}

	private static ViewPart.TrainRow train(CivWorldState state, TrainState train, Map<Integer, String> names) {
		int from = train.route.isEmpty() ? state.rail.villageOf(train.atNode) : train.service.nextStop();
		List<Integer> choices = state.villages.stream().map(village -> village.id)
			.filter(village -> RailDeals.mayStop(state, train.villageId, village))
			.filter(village -> RailPaths.reachable(state.rail, from, village)).sorted().toList();
		Optional<String> noWayTo = Optional.of(train).filter(t -> RailTraffic.hasNoWay(state.rail, t))
			.map(t -> names.getOrDefault(t.service.nextStop(), ""));
		return new ViewPart.TrainRow(train.id, train.phase, train.food, new TreeMap<>(train.cargo),
			train.passengers.size(), List.copyOf(train.cars), new TreeMap<>(train.orders),
			stops(train.service.stops(), names), stops(choices, names), noWayTo);
	}

	private static List<ViewPart.StopRow> stops(List<Integer> villages, Map<Integer, String> names) {
		return villages.stream().map(id -> new ViewPart.StopRow(id, names.getOrDefault(id, ""))).toList();
	}

	public static Set<Integer> realm(CivWorldState state, int villageId) {
		return Kingdoms.of(state, villageId)
			.map(k -> k.villageIds)
			.<Set<Integer>>map(Set::copyOf)
			.orElse(Set.of(villageId));
	}

	private static Optional<ViewPart.StationRow> station(CivWorldState state, int villageId, String name) {
		List<RailNode> nodes = RailOrders.stationNodes(state, villageId);
		if (nodes.isEmpty()) {
			return Optional.empty();
		}
		double x = nodes.stream().mapToDouble(n -> n.position().x()).average().orElse(0);
		double z = nodes.stream().mapToDouble(n -> n.position().z()).average().orElse(0);
		return Optional.of(new ViewPart.StationRow(villageId, name, (int) Math.round(x), (int) Math.round(z)));
	}

	private static ViewPart.LineRow row(CivWorldState state, RailEdge edge, Map<Integer, String> names) {
		List<ViewPart.TrainRow> trains = state.rail.trains.stream()
			.filter(t -> RailTraffic.uses(state.rail, t, edge.id))
			.sorted(Comparator.comparingInt(t -> t.id))
			.map(t -> train(state, t, names))
			.toList();
		boolean open = edge.status == EdgeStatus.ACTIVE;
		double length = edge.segments.isEmpty() ? 0 : open ? edge.length() : edge.lengthToBuild();
		String end = edge.isASiding() ? SidingOrders.campOf(state, edge) : name(edge.toNode, state, names);
		return new ViewPart.LineRow(edge.id, name(edge.fromNode, state, names), end,
			edge.status, edge.builtDistance, length, edge.cost, trains, state.rail.villageOf(edge.fromNode),
			state.rail.villageOf(edge.toNode), open ? TrainDispatch.longestTrain(state.rail, edge) : 0,
			open && RailTraffic.hasRoom(state.rail, edge), edge.tracks, edge.laying,
			RailOrders.canGrow(state.rail, edge) && RailOrders.mostTracks(state, edge) > edge.tracks, quotes(state, edge),
			edge.ordered.isPresent(), edge.isABranch(), RailOrders.levelForOneMoreTrack(state, edge));
	}

	private static List<ViewPart.QuoteRow> quotes(CivWorldState state, RailEdge edge) {
		return edge.quotes.stream()
			.map(quote -> new ViewPart.QuoteRow(quote, Math.max(0, quote.expiresAt() - state.lastTick))).toList();
	}

	private static String name(int nodeId, CivWorldState state, Map<Integer, String> names) {
		return names.getOrDefault(state.rail.villageOf(nodeId), "");
	}
}
