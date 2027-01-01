package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.rail.train.Visitor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class RailNetwork {
	public final List<RailNode> nodes = new ArrayList<>();
	public final List<RailEdge> edges = new ArrayList<>();
	public final List<Integer> surveys = new ArrayList<>();
	public final Map<Integer, Set<Pos>> reservedByNode = new TreeMap<>();
	public final List<RailEdge> retiredThroats = new ArrayList<>();
	public final List<TrainState> trains = new ArrayList<>();
	public final Map<Section, Integer> sectionHolder = new TreeMap<>();
	public final List<FlatCrossing> crossings = new ArrayList<>();
	public final List<Siding> sidings = new ArrayList<>();
	public final List<RailDeal> deals = new ArrayList<>();
	public final List<Visitor> visitors = new ArrayList<>();
	public int nextId = 1;

	public Optional<RailDeal> dealOn(int edgeId) {
		return deals.stream().filter(deal -> deal.edgeId == edgeId).findFirst();
	}

	public Optional<RailDeal> deal(int id) {
		return deals.stream().filter(deal -> deal.id == id).findFirst();
	}

	public record Curve(RailEdge edge, int lane) {
		public RailSpline spline() {
			return edge.spline(lane);
		}
	}

	public List<Curve> openCurves() {
		return edges.stream().filter(edge -> !edge.divided && !edge.segments.isEmpty() && edge.kind.carriesTrains(edge.status))
			.flatMap(edge -> edge.lanes().stream().map(lane -> new Curve(edge, lane))).toList();
	}

	public void hold(RailEdge edge, int trainId) {
		Section.of(edge).forEach(section -> sectionHolder.put(section, trainId));
	}

	public void holdIfFree(RailEdge edge, int trainId) {
		Section.of(edge).forEach(section -> sectionHolder.putIfAbsent(section, trainId));
	}

	public boolean mayTake(Section section, int trainId) {
		return sectionHolder.getOrDefault(section, trainId) == trainId
			&& sectionHolder.entrySet().stream().noneMatch(held -> held.getValue() != trainId && crosses(section, held.getKey()));
	}

	private boolean crosses(Section section, Section other) {
		Optional<RailEdge> way = throatOf(section);
		return way.isPresent() && throatOf(other)
			.filter(its -> Gate.crosses(way.get(), section.lane(), its, other.lane())).isPresent();
	}

	private Optional<RailEdge> throatOf(Section way) {
		return way.index() == Section.WAY ? edge(way.edgeId()).filter(edge -> edge.kind == EdgeKind.THROAT)
			: Optional.empty();
	}

	public void release(Section section, int trainId) {
		sectionHolder.remove(section, trainId);
	}

	public void releaseEdge(int edgeId, int trainId) {
		sectionHolder.entrySet().removeIf(held -> held.getKey().edgeId() == edgeId && held.getValue() == trainId);
	}

	public void releaseAll(int trainId) {
		sectionHolder.values().removeIf(holder -> holder == trainId);
	}

	public boolean isHeld(int edgeId) {
		return holders(edgeId).findAny().isPresent();
	}

	public boolean isHeldByACraft(int edgeId, int lane) {
		return sectionHolder.entrySet().stream().anyMatch(held -> held.getKey().edgeId() == edgeId
			&& (held.getKey().lane() == lane || held.getKey().lane() == Section.JOINT)
			&& held.getValue() < TrainState.NONE);
	}

	public boolean isHeldBy(int edgeId, int trainId) {
		return holders(edgeId).anyMatch(holder -> holder == trainId);
	}

	public boolean isFreeFor(int edgeId, int trainId) {
		return holders(edgeId).allMatch(holder -> holder == trainId);
	}

	private Stream<Integer> holders(int edgeId) {
		return sectionHolder.entrySet().stream().filter(held -> held.getKey().edgeId() == edgeId).map(Map.Entry::getValue);
	}

	public Optional<TrainState> train(int id) {
		return trains.stream().filter(t -> t.id == id).findFirst();
	}

	public int newId() {
		return nextId++;
	}

	public Optional<RailNode> node(int id) {
		return nodes.stream().filter(n -> n.id() == id).findFirst();
	}

	public int villageOf(int nodeId) {
		return node(nodeId).map(RailNode::villageId).orElse(RailEdge.NONE);
	}

	public Optional<RailEdge> edge(int id) {
		return edges.stream().filter(e -> e.id == id).findFirst();
	}

	public List<FlatCrossing> crossingsOn(int edgeId) {
		return crossings.stream().filter(crossing -> crossing.isOn(edgeId)).toList();
	}

	public record Shared(Section section, Range range) {
	}

	public List<Shared> sharedOn(RailEdge edge, int lane) {
		List<Range> joints = edge.jointsOn(lane);
		return Stream.concat(
			crossingsOn(edge.id).stream().flatMap(crossing -> crossing.range(edge.id, lane).stream()
				.map(range -> new Shared(crossing.section(), range))),
			IntStream.range(0, joints.size()).mapToObj(joint -> new Shared(Section.joint(edge, joint), joints.get(joint))))
			.toList();
	}

	public void setCrossings(int edgeId, List<FlatCrossing> now) {
		List<FlatCrossing> before = crossingsOn(edgeId);
		crossings.removeAll(before);
		for (FlatCrossing crossing : now) {
			int id = before.stream().filter(crossing::isAtThePlaceOf).mapToInt(FlatCrossing::id)
				.filter(known -> crossings.stream().noneMatch(used -> used.id() == known)).findFirst()
				.orElseGet(this::newId);
			crossings.add(crossing.withId(id));
		}
		before.stream().filter(old -> crossings.stream().noneMatch(crossing -> crossing.id() == old.id()))
			.forEach(gone -> sectionHolder.remove(gone.section()));
	}

	public void removeLine(RailEdge line) {
		edges.remove(line);
		setCrossings(line.id, List.of());
		deals.removeIf(deal -> deal.edgeId == line.id);
		if (line.isASiding()) {
			forgetSiding(line);
			nodes.removeIf(node -> node.id() == line.toNode);
		}
	}

	public void forgetSiding(RailEdge line) {
		sidings.removeIf(siding -> siding.edgeId() == line.id);
		reservedByNode.remove(line.toNode);
	}

	public Optional<Siding> siding(int edgeId) {
		return sidings.stream().filter(siding -> siding.edgeId() == edgeId).findFirst();
	}

	public void replaceSiding(Siding siding) {
		sidings.replaceAll(known -> known.edgeId() == siding.edgeId() ? siding : known);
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
		n.surveys.addAll(surveys);
		edges.forEach(e -> n.edges.add(e.copy()));
		reservedByNode.forEach((id, cells) -> n.reservedByNode.put(id, Set.copyOf(cells)));
		retiredThroats.forEach(e -> n.retiredThroats.add(e.copy()));
		trains.forEach(t -> n.trains.add(t.copy()));
		n.sectionHolder.putAll(sectionHolder);
		n.crossings.addAll(crossings);
		n.sidings.addAll(sidings);
		deals.forEach(deal -> n.deals.add(deal.copy()));
		visitors.forEach(visitor -> n.visitors.add(visitor.copy()));
		n.nextId = nextId;
		return n;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof RailNetwork n
			&& nodes.equals(n.nodes)
			&& surveys.equals(n.surveys)
			&& edges.equals(n.edges)
			&& reservedByNode.equals(n.reservedByNode)
			&& retiredThroats.equals(n.retiredThroats)
			&& trains.equals(n.trains)
			&& sectionHolder.equals(n.sectionHolder)
			&& crossings.equals(n.crossings)
			&& sidings.equals(n.sidings)
			&& deals.equals(n.deals)
			&& visitors.equals(n.visitors)
			&& nextId == n.nextId;
	}

	@Override
	public int hashCode() {
		return Objects.hash(nodes, surveys, edges, reservedByNode, retiredThroats, trains, sectionHolder, crossings, sidings,
			deals, visitors, nextId);
	}
}
