package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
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
			.filter(e -> e.kind == EdgeKind.MAIN && e.status != EdgeStatus.ABANDONED && realm.contains(e.ownerVillageId))
			.sorted(Comparator.comparingInt(e -> e.id))
			.map(e -> row(state, e, names))
			.toList();
		List<ViewPart.StationRow> stations = state.villages.stream()
			.filter(v -> realm.contains(v.id))
			.sorted(Comparator.comparingInt(v -> v.id))
			.flatMap(v -> station(state, v.id, v.name).stream())
			.toList();
		return new ViewPart.LinesPart(rows, stations, new ViewPart.RailTerms(settings.coinsPerBlock(),
			settings.maxRouteLength(), settings.wagonItems(), settings.coachSeats()));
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
			.filter(t -> t.mainEdgeId == edge.id)
			.sorted(Comparator.comparingInt(t -> t.id))
			.map(t -> new ViewPart.TrainRow(t.id, t.phase, t.food, new TreeMap<>(t.cargo), t.passengers.size(),
				List.copyOf(t.cars), new TreeMap<>(t.orders)))
			.toList();
		double length = edge.segments.isEmpty() ? 0 : edge.length();
		boolean open = edge.status == EdgeStatus.ACTIVE;
		return new ViewPart.LineRow(edge.id, name(edge.fromNode, state, names), name(edge.toNode, state, names),
			edge.status, edge.builtDistance, length, edge.cost, trains, village(state, edge.fromNode),
			village(state, edge.toNode), open ? TrainDispatch.longestTrain(state.rail, edge) : 0,
			open ? RailRules.maxTrains(state.rail, edge) : 0, quote(state, edge));
	}

	private static Optional<ViewPart.QuoteRow> quote(CivWorldState state, RailEdge edge) {
		if (edge.status != EdgeStatus.QUOTED || edge.quote == null) {
			return Optional.empty();
		}
		LineQuote q = edge.quote;
		return Optional.of(new ViewPart.QuoteRow(q.track(), q.earthwork(), q.bridges(), q.cantilevers(),
			Math.max(0, q.expiresAt() - state.lastTick)));
	}

	private static int village(CivWorldState state, int nodeId) {
		return state.rail.node(nodeId).map(RailNode::villageId).orElse(RailEdge.NONE);
	}

	private static String name(int nodeId, CivWorldState state, Map<Integer, String> names) {
		return names.getOrDefault(village(state, nodeId), "");
	}
}
