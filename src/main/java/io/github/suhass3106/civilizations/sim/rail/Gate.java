package io.github.suhass3106.civilizations.sim.rail;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class Gate {
	public static final int MIDDLE = 0;
	public static final int OUTERMOST = 2;
	public static final int NO_GATE = OUTERMOST + 1;
	private static final int ROOM_TO_GROW = 2;
	private static final int ALL_FREE = 2 * OUTERMOST + 1;

	private Gate() {
	}

	public static Vec3d position(RailNode node, int place) {
		return node.position().add(right(node.outward()).scale(place * RailEdge.TRACK_GAP));
	}

	public static JunctionSpec place(RailNode node, int place) {
		return new JunctionSpec(position(node, place), node.outward());
	}

	public static int placeAtStart(RailEdge line, int lane) {
		return line.fromPlace + line.side * lane;
	}

	public static int placeAtEnd(RailEdge line, int lane) {
		return line.toPlace - line.side * lane;
	}

	public static int placeAt(RailEdge line, int lane, int nodeId) {
		int track = Math.min(lane, line.tracks - 1);
		return line.fromNode == nodeId ? placeAtStart(line, track) : placeAtEnd(line, track);
	}

	private static Set<Integer> places(RailNetwork network, int nodeId, Predicate<RailEdge> counts) {
		return network.edges.stream().filter(line -> line.kind == EdgeKind.MAIN).filter(counts)
			.flatMap(line -> line.lanes().stream().flatMap(lane -> places(line, lane, nodeId)))
			.collect(Collectors.toCollection(TreeSet::new));
	}

	public static List<Integer> freePlaces(RailNetwork network, int nodeId) {
		Set<Integer> used = places(network, nodeId, line -> !line.status.isDead());
		return IntStream.rangeClosed(-OUTERMOST, OUTERMOST).boxed().filter(place -> !used.contains(place)).toList();
	}

	public static int tracksAtLevel(int stationLevel) {
		return switch (stationLevel) {
			case 0, 1, 2 -> 1;
			case 3 -> 2;
			case 4 -> 3;
			default -> 2 * OUTERMOST + 1;
		};
	}

	public static int tracksWithRoom(RailNetwork network, RailEdge line) {
		List<Integer> freeAtStart = freePlaces(network, line.fromNode);
		List<Integer> freeAtEnd = freePlaces(network, line.toNode);
		return (int) IntStream.iterate(RailEdge.FIRST_TRACK, lane -> lane < line.tracks
			|| freeAtStart.contains(placeAtStart(line, lane)) && freeAtEnd.contains(placeAtEnd(line, lane)),
			lane -> lane + 1).count();
	}

	public record Places(int from, int to, int side) {
	}

	public static int room(RailNetwork network, int fromNode, int toNode, Places places) {
		return room(freePlaces(network, fromNode), freePlaces(network, toNode), places);
	}

	private static int room(List<Integer> freeAtStart, List<Integer> freeAtEnd, Places places) {
		return Math.min(room(freeAtStart, places.from, places.side), room(freeAtEnd, places.to, -places.side));
	}

	public static Optional<Places> choose(RailNetwork network, int fromNode, int toNode) {
		List<Integer> freeAtStart = freePlaces(network, fromNode);
		List<Integer> freeAtEnd = freePlaces(network, toNode);
		ToIntFunction<Places> room = places -> room(freeAtStart, freeAtEnd, places);
		return Stream.of(1, -1)
			.flatMap(side -> freeAtStart.stream()
				.flatMap(from -> freeAtEnd.stream().map(to -> new Places(from, to, side))))
			.max(Comparator.<Places>comparingInt(places -> Math.min(room.applyAsInt(places), ROOM_TO_GROW))
				.thenComparingInt(places -> spacing(freeAtStart, places.from) + spacing(freeAtEnd, places.to))
				.thenComparingInt(room));
	}

	private static int room(List<Integer> free, int place, int direction) {
		return (int) IntStream.iterate(place, free::contains, next -> next + direction).count();
	}

	private static int spacing(List<Integer> free, int place) {
		return IntStream.rangeClosed(-OUTERMOST, OUTERMOST).filter(used -> !free.contains(used))
			.map(used -> Math.abs(used - place)).min().orElse(ALL_FREE);
	}

	public static List<RailEdge> layPlaces(RailNetwork network) {
		return network.edges.stream().filter(edge -> edge.kind == EdgeKind.THROAT)
			.filter(throat -> addPlaces(throat, places(network, throat.fromNode, line -> line.status.isLaid())))
			.toList();
	}

	private static boolean addPlaces(RailEdge throat, Set<Integer> places) {
		boolean isNew = !throat.places.containsAll(places);
		places.addAll(throat.places);
		throat.places = List.copyOf(places);
		return isNew;
	}

	private static Stream<Integer> places(RailEdge line, int lane, int nodeId) {
		return Stream.of(line.fromNode, line.toNode).filter(node -> node == nodeId).distinct()
			.map(node -> placeAt(line, lane, node));
	}

	public static boolean crosses(RailEdge throat, int place, RailEdge other, int otherPlace) {
		Vec3d right = throat.spline().right(0).scale(-1);
		double tracksApart = throat.segments.getFirst().p3().subtract(other.segments.getFirst().p3()).dot(right);
		return throat.fromNode == other.fromNode && (place - otherPlace) * tracksApart <= 0;
	}

	public static double endOfWay(RailEdge throat, int place) {
		return throat.spline(place).endOf(0);
	}

	private static Vec3d right(CardinalDir outward) {
		return outward.vector().cross(Vec3d.UP);
	}
}
