package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class RailLines {
	private RailLines() {
	}

	public static ViewPart.LinesPart of(CivWorldState state, int villageId) {
		Set<Integer> realm = state.kingdoms.stream()
			.filter(k -> k.villageIds.contains(villageId))
			.findFirst()
			.map(k -> k.villageIds)
			.<Set<Integer>>map(Set::copyOf)
			.orElse(Set.of(villageId));
		Map<Integer, String> names = state.villages.stream().collect(Collectors.toMap(v -> v.id, v -> v.name));
		List<ViewPart.LineRow> rows = state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status != EdgeStatus.ABANDONED && realm.contains(e.ownerVillageId))
			.sorted(Comparator.comparingInt(e -> e.id))
			.map(e -> row(state, e, names))
			.toList();
		return new ViewPart.LinesPart(rows);
	}

	private static ViewPart.LineRow row(CivWorldState state, RailEdge edge, Map<Integer, String> names) {
		List<ViewPart.TrainRow> trains = state.rail.trains.stream()
			.filter(t -> t.mainEdgeId == edge.id)
			.sorted(Comparator.comparingInt(t -> t.id))
			.map(t -> new ViewPart.TrainRow(t.id, t.phase, t.food, new TreeMap<>(t.cargo), t.passengers.size()))
			.toList();
		double length = edge.segments.isEmpty() ? 0 : edge.length();
		return new ViewPart.LineRow(edge.id, name(state, edge.fromNode, names), name(state, edge.toNode, names),
			edge.status, edge.builtDistance, length, edge.cost, trains);
	}

	private static String name(CivWorldState state, int nodeId, Map<Integer, String> names) {
		return state.rail.node(nodeId).map(RailNode::villageId).map(id -> names.getOrDefault(id, "")).orElse("");
	}
}
