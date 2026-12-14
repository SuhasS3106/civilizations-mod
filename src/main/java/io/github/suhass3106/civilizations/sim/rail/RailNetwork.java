package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public final class RailNetwork {
	public final List<RailNode> nodes = new ArrayList<>();
	public final List<RailEdge> edges = new ArrayList<>();
	public final Map<Integer, Set<Pos>> reservedByNode = new TreeMap<>();
	public final List<RailEdge> retiredThroats = new ArrayList<>();
	public int nextId = 1;

	public int newId() {
		return nextId++;
	}

	public Optional<RailNode> node(int id) {
		return nodes.stream().filter(n -> n.id() == id).findFirst();
	}

	public Optional<RailEdge> edge(int id) {
		return edges.stream().filter(e -> e.id == id).findFirst();
	}

	public void replaceNode(RailNode node) {
		for (int i = 0; i < nodes.size(); i++) {
			if (nodes.get(i).id() == node.id()) {
				nodes.set(i, node);
				return;
			}
		}
		throw new IllegalArgumentException("No rail node with id " + node.id());
	}

	public RailNetwork copy() {
		RailNetwork n = new RailNetwork();
		n.nodes.addAll(nodes);
		edges.forEach(e -> n.edges.add(e.copy()));
		reservedByNode.forEach((id, cells) -> n.reservedByNode.put(id, Set.copyOf(cells)));
		retiredThroats.forEach(e -> n.retiredThroats.add(e.copy()));
		n.nextId = nextId;
		return n;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof RailNetwork n
			&& nodes.equals(n.nodes)
			&& edges.equals(n.edges)
			&& reservedByNode.equals(n.reservedByNode)
			&& retiredThroats.equals(n.retiredThroats)
			&& nextId == n.nextId;
	}

	@Override
	public int hashCode() {
		return Objects.hash(nodes, edges, reservedByNode, retiredThroats, nextId);
	}
}
