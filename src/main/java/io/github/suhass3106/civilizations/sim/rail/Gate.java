package io.github.suhass3106.civilizations.sim.rail;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class Gate {
	public static final int MIDDLE = 0;
	public static final int OUTERMOST = 2;

	private Gate() {
	}

	public static Vec3d position(RailNode node, int place) {
		return node.position().add(right(node.outward()).scale(place * RailEdge.TRACK_GAP));
	}

	public static int placeAtStart(RailEdge line, int lane) {
		return line.fromPlace + line.side * lane;
	}

	public static int placeAtEnd(RailEdge line, int lane) {
		return line.toPlace - line.side * lane;
	}

	public static int placeAt(RailEdge line, int lane, int nodeId) {
		return line.fromNode == nodeId ? placeAtStart(line, lane) : placeAtEnd(line, lane);
	}

	public static List<Integer> usedPlaces(RailNetwork network, int nodeId) {
		return network.edges.stream()
			.filter(line -> line.kind == EdgeKind.MAIN && line.status != EdgeStatus.ABANDONED)
			.flatMap(line -> IntStream.range(0, line.tracks).boxed().flatMap(lane -> places(line, lane, nodeId)))
			.distinct().sorted().toList();
	}

	public static List<Integer> freePlaces(RailNetwork network, int nodeId) {
		List<Integer> used = usedPlaces(network, nodeId);
		return IntStream.rangeClosed(-OUTERMOST, OUTERMOST).boxed().filter(place -> !used.contains(place)).toList();
	}

	private static Stream<Integer> places(RailEdge line, int lane, int nodeId) {
		return Stream.concat(line.fromNode == nodeId ? Stream.of(placeAtStart(line, lane)) : Stream.empty(),
			line.toNode == nodeId ? Stream.of(placeAtEnd(line, lane)) : Stream.empty());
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
