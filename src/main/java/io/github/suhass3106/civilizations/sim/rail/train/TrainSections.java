package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Section;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public final class TrainSections {
	private record Piece(Section section, double start, double end, boolean isCrossing) {
		private Piece(Section section, double start, double end) {
			this(section, start, end, false);
		}
	}

	private TrainSections() {
	}

	public static void take(RailNetwork network, TrainState train, RouteChain chain, double reach) {
		List<Piece> ahead = pieces(network, train, chain).stream().filter(piece -> piece.end > train.distance).toList();
		double limit = train.distance + reach;
		for (Piece piece : ahead) {
			double behindIt = piece.end + train.length();
			if (piece.start > limit || !network.mayTake(piece.section, train.id)
					|| piece.isCrossing && !isHeldBy(network, train, piece) && !isFree(network, train, ahead, behindIt)) {
				return;
			}
			network.sectionHolder.put(piece.section, train.id);
			limit = piece.isCrossing ? Math.max(limit, behindIt) : limit;
		}
	}

	private static boolean isHeldBy(RailNetwork network, TrainState train, Piece piece) {
		return network.sectionHolder.getOrDefault(piece.section, TrainState.NONE) == train.id;
	}

	private static boolean isFree(RailNetwork network, TrainState train, List<Piece> ahead, double behindTheCrossing) {
		double limit = behindTheCrossing;
		for (Piece piece : ahead) {
			if (piece.start >= limit) {
				return true;
			}
			if (!network.mayTake(piece.section, train.id)) {
				return false;
			}
			limit = piece.isCrossing ? Math.max(limit, piece.end + train.length()) : limit;
		}
		return true;
	}

	public static double signal(RailNetwork network, TrainState train, RouteChain chain) {
		for (Piece piece : pieces(network, train, chain)) {
			if (piece.end > train.distance && !isHeldBy(network, train, piece)) {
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
		below(network, train, chain).forEach(piece -> network.sectionHolder.put(piece.section, train.id));
	}

	public static boolean holdsItsBody(RailNetwork network, TrainState train, RouteChain chain) {
		return below(network, train, chain).stream().allMatch(piece -> isHeldBy(network, train, piece));
	}

	private static List<Piece> below(RailNetwork network, TrainState train, RouteChain chain) {
		double rear = train.distance - train.length();
		return pieces(network, train, chain).stream()
			.filter(piece -> piece.start < train.distance && piece.end > rear).toList();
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
			network.edge(directed.edgeId()).ifPresent(edge -> pieces.addAll(crossings(network, edge, directed, start)));
		}
		pieces.sort(Comparator.comparingDouble(Piece::start));
		return pieces;
	}

	private static List<Piece> crossings(RailNetwork network, RailEdge edge, DirectedEdge way, double start) {
		double length = edge.spline(way.lane()).length();
		return network.crossingsOn(edge.id).stream().flatMap(crossing -> crossing.range(edge.id, way.lane()).stream()
			.map(range -> way.reversed()
				? new Piece(crossing.section(), start + length - range.end(), start + length - range.start(), true)
				: new Piece(crossing.section(), start + range.start(), start + range.end(), true))).toList();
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
