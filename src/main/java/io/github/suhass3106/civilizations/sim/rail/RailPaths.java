package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.rail.train.RailRules;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class RailPaths {
	public static final double TURN = 320;

	public record Leg(int edgeId, boolean reversed) {
		public int startNode(RailEdge line) {
			return reversed ? line.toNode : line.fromNode;
		}

		public int endNode(RailEdge line) {
			return reversed ? line.fromNode : line.toNode;
		}
	}

	public record Path(List<Leg> legs, double length) {
		public List<Integer> villages(RailNetwork network) {
			List<Integer> villages = new ArrayList<>();
			for (Leg leg : legs) {
				RailEdge line = network.edge(leg.edgeId()).orElseThrow();
				if (villages.isEmpty()) {
					villages.add(network.villageOf(leg.startNode(line)));
				}
				villages.add(network.villageOf(leg.endNode(line)));
			}
			return villages;
		}
	}

	private record Arrival(RailNode node, double length, Leg leg, Arrival before) {
		private Path path() {
			Deque<Leg> legs = new ArrayDeque<>();
			for (Arrival at = this; at.leg != null; at = at.before) {
				legs.addFirst(at.leg);
			}
			return new Path(List.copyOf(legs), length);
		}
	}

	private static final Comparator<Arrival> ORDER =
		Comparator.comparingDouble(Arrival::length).thenComparingInt(arrival -> arrival.node.id());

	private RailPaths() {
	}

	public static boolean reachable(RailNetwork network, int fromVillage, int toVillage) {
		return find(network, fromVillage, toVillage).isPresent();
	}

	public static Optional<Path> find(RailNetwork network, int fromVillage, int toVillage) {
		return search(network, network.nodes.stream().filter(node -> node.villageId() == fromVillage).toList(),
			toVillage, RailEdge::open);
	}

	public static Optional<Path> from(RailNetwork network, RailNode track, int toVillage) {
		return from(network, track, toVillage, RailEdge::open);
	}

	public static Optional<Path> from(RailNetwork network, RailNode track, int toVillage,
			Predicate<RailEdge> isPassable) {
		return search(network, List.of(track), toVillage, isPassable);
	}

	private static Optional<Path> search(RailNetwork network, List<RailNode> starts, int toVillage,
			Predicate<RailEdge> isPassable) {
		PriorityQueue<Arrival> open = new PriorityQueue<>(ORDER);
		starts.forEach(node -> open.add(new Arrival(node, 0, null, null)));
		Set<Integer> done = new HashSet<>();
		while (!open.isEmpty()) {
			Arrival at = open.poll();
			if (at.node.villageId() == toVillage) {
				return Optional.of(at.path());
			}
			if (done.add(at.node.id())) {
				exits(network, at.node).forEach(exit -> {
					double station = at.leg == null ? 0 : throughStation(network, at.node, exit);
					legs(network, exit, isPassable).forEach(leg -> open.add(arrive(network, at, station, leg)));
				});
			}
		}
		return Optional.empty();
	}

	private static double throughStation(RailNetwork network, RailNode arrival, RailNode exit) {
		return exit.id() == arrival.id() ? TURN : trackLength(network, exit);
	}

	private static Arrival arrive(RailNetwork network, Arrival from, double station, Leg leg) {
		RailEdge line = network.edge(leg.edgeId()).orElseThrow();
		return new Arrival(network.node(leg.endNode(line)).orElseThrow(), from.length + station + line.length(), leg, from);
	}

	private static Stream<RailNode> exits(RailNetwork network, RailNode arrival) {
		return network.nodes.stream()
			.filter(node -> node.stationBuildingId() != RailNode.NO_STATION
				&& node.villageId() == arrival.villageId() && node.stationBuildingId() == arrival.stationBuildingId()
				&& !RailRules.tracks(network, node.id()).isEmpty())
			.sorted(Comparator.comparingInt(RailNode::id));
	}

	private static Stream<Leg> legs(RailNetwork network, RailNode exit, Predicate<RailEdge> isPassable) {
		return network.edges.stream()
			.filter(line -> line.kind == EdgeKind.MAIN && isPassable.test(line))
			.filter(line -> line.fromNode == exit.id() || line.toNode == exit.id())
			.sorted(Comparator.comparingInt(line -> line.id))
			.map(line -> new Leg(line.id, line.toNode == exit.id()));
	}

	private static double trackLength(RailNetwork network, RailNode exit) {
		return RailRules.tracks(network, exit.id()).stream()
			.mapToDouble(near -> near.length() + RailRules.farThroat(network, near).map(RailEdge::length).orElse(0.0))
			.min().orElse(0);
	}
}
