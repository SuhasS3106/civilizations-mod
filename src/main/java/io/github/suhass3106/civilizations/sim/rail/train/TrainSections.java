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
import java.util.Set;
import java.util.stream.Collectors;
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
		for (Piece piece : reached(train, ahead, train.distance + reach)) {
			if (!network.mayTake(piece.section, train.id) || piece.isCrossing && !isHeldBy(network, train, piece)
					&& !areFree(network, train, reached(train, ahead, piece.end + train.length()))) {
				return;
			}
			network.sectionHolder.put(piece.section, train.id);
		}
	}

	private static List<Piece> reached(TrainState train, List<Piece> ahead, double reach) {
		List<Piece> reached = new ArrayList<>();
		double limit = reach;
		for (Piece piece : ahead) {
			if (piece.start > limit) {
				break;
			}
			reached.add(piece);
			limit = piece.isCrossing ? Math.max(limit, piece.end + train.length()) : limit;
		}
		return reached;
	}

	private static boolean isHeldBy(RailNetwork network, TrainState train, Piece piece) {
		return network.sectionHolder.getOrDefault(piece.section, TrainState.NONE) == train.id;
	}

	private static boolean areFree(RailNetwork network, TrainState train, List<Piece> pieces) {
		return pieces.stream().allMatch(piece -> network.mayTake(piece.section, train.id));
	}

	public static double signal(RailNetwork network, TrainState train, RouteChain chain) {
		for (Piece piece : pieces(network, train, chain)) {
			if (piece.end > train.distance && !isHeldBy(network, train, piece)) {
				return Math.max(train.distance, piece.start);
			}
		}
		return Double.POSITIVE_INFINITY;
	}

	public static void release(RailNetwork network, TrainState train, RouteChain chain, double reach) {
		int last = train.route.getLast().edgeId();
		double rear = train.distance - train.length();
		List<Piece> pieces = pieces(network, train, chain);
		Set<Section> needed = reached(train, pieces.stream().filter(piece -> piece.end > rear).toList(),
			train.distance + reach).stream().map(Piece::section).collect(Collectors.toSet());
		for (Piece piece : pieces) {
			if (rear >= piece.end && piece.section.edgeId() != last && !needed.contains(piece.section)
					&& !isTheTrackToComeBackTo(network, train, piece.section)) {
				network.release(piece.section, train.id);
			}
		}
	}

	private static boolean isTheTrackToComeBackTo(RailNetwork network, TrainState train, Section section) {
		return train.siding != TrainState.NONE && network.edge(section.edgeId())
			.filter(edge -> edge.kind == EdgeKind.THROAT && Section.of(edge).contains(section)).isPresent();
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
			network.edge(directed.edgeId()).ifPresent(edge -> pieces.addAll(shared(network, edge, directed, start)));
		}
		pieces.sort(Comparator.comparingDouble(Piece::start));
		return pieces;
	}

	private static List<Piece> shared(RailNetwork network, RailEdge edge, DirectedEdge way, double start) {
		double length = edge.spline(way.lane()).length();
		return network.sharedOn(edge, way.lane()).stream().map(shared -> way.reversed()
			? new Piece(shared.section(), start + length - shared.range().end(), start + length - shared.range().start(), true)
			: new Piece(shared.section(), start + shared.range().start(), start + shared.range().end(), true)).toList();
	}

	private static List<Piece> toTheFirstPlaceToWait(RailNetwork network, TrainState train, DirectedEdge way) {
		RailEdge line = network.edge(way.edgeId()).orElseThrow();
		List<Piece> pieces = new ArrayList<>(pieces(line, way, 0));
		pieces.addAll(shared(network, line, way, 0));
		pieces.sort(Comparator.comparingDouble(Piece::start));
		return reached(train, pieces, train.length());
	}

	static boolean mayEnter(RailNetwork network, TrainState train, DirectedEdge way) {
		return areFree(network, train, toTheFirstPlaceToWait(network, train, way));
	}

	static void enter(RailNetwork network, TrainState train, DirectedEdge way) {
		toTheFirstPlaceToWait(network, train, way)
			.forEach(piece -> network.sectionHolder.put(piece.section, train.id));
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
