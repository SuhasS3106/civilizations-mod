package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public final class TrainSections {
	private record Piece(Section section, double start, double end) {
	}

	private TrainSections() {
	}

	public static void take(RailNetwork network, TrainState train, RouteChain chain, double reach) {
		for (Piece piece : pieces(network, train, chain)) {
			if (piece.end <= train.distance) {
				continue;
			}
			if (piece.start > train.distance + reach || !network.mayTake(piece.section, train.id)) {
				return;
			}
			network.sectionHolder.put(piece.section, train.id);
		}
	}

	public static double signal(RailNetwork network, TrainState train, RouteChain chain) {
		for (Piece piece : pieces(network, train, chain)) {
			Integer holder = network.sectionHolder.get(piece.section);
			if (piece.end > train.distance && (holder == null || holder != train.id)) {
				return Math.max(train.distance, piece.start);
			}
		}
		return Double.POSITIVE_INFINITY;
	}

	public static void release(RailNetwork network, TrainState train, RouteChain chain) {
		int last = train.route.getLast().edgeId();
		double rear = train.distance - train.length();
		for (Piece piece : pieces(network, train, chain)) {
			if (rear >= piece.end && piece.section.edgeId() != last) {
				network.release(piece.section, train.id);
			}
		}
	}

	public static void holdBody(RailNetwork network, TrainState train, RouteChain chain) {
		below(network, train, chain).forEach(section -> network.sectionHolder.put(section, train.id));
	}

	public static boolean holdsItsBody(RailNetwork network, TrainState train, RouteChain chain) {
		return below(network, train, chain).stream()
			.allMatch(section -> network.sectionHolder.getOrDefault(section, TrainState.NONE) == train.id);
	}

	private static List<Section> below(RailNetwork network, TrainState train, RouteChain chain) {
		double rear = train.distance - train.length();
		return pieces(network, train, chain).stream()
			.filter(piece -> piece.start < train.distance && piece.end > rear).map(Piece::section).toList();
	}

	private static List<Piece> pieces(RailNetwork network, TrainState train, RouteChain chain) {
		List<Piece> pieces = new ArrayList<>();
		for (int part = 0; part < train.route.size(); part++) {
			DirectedEdge directed = train.route.get(part);
			double start = chain.startOf(part);
			boolean stopsHere = part == train.route.size() - 1;
			network.edge(directed.edgeId()).ifPresent(edge -> pieces.addAll(
				edge.kind == EdgeKind.THROAT && !(stopsHere && directed.reversed()) ? throatPieces(edge, directed, start)
					: pieces(edge, directed, start)));
		}
		return pieces;
	}

	private static List<Piece> throatPieces(RailEdge throat, DirectedEdge way, double start) {
		Section inTheGate = Section.way(throat, way.lane());
		Section track = Section.of(throat, way.lane()).getFirst();
		double length = throat.spline(way.lane()).length();
		double gate = Gate.endOfWay(throat, way.lane());
		return way.reversed()
			? List.of(new Piece(track, start, start + length - gate), new Piece(inTheGate, start + length - gate, start + length))
			: List.of(new Piece(inTheGate, start, start + gate), new Piece(track, start + gate, start + length));
	}

	private static List<Piece> pieces(RailEdge edge, DirectedEdge way, double start) {
		List<Section> sections = Section.of(edge, way.lane());
		List<Section> inOrder = way.reversed() ? sections.reversed() : sections;
		double each = edge.spline(way.lane()).length() / sections.size();
		return IntStream.range(0, sections.size())
			.mapToObj(i -> new Piece(inOrder.get(i), start + each * i, start + each * (i + 1))).toList();
	}
}
