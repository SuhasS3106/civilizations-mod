package io.github.suhass3106.civilizations.sim.rail;

import java.util.List;
import java.util.stream.IntStream;

public final class Gate {
	public static final int PLACES = 5;
	public static final int MIDDLE = 2;

	private Gate() {
	}

	public static Vec3d position(RailNode node, int place) {
		return node.position().add(right(node.outward()).scale((place - MIDDLE) * RailEdge.TRACK_GAP));
	}

	public static int placeAtStart(RailEdge line, int lane) {
		return line.fromPlace + line.side * lane;
	}

	public static int placeAtEnd(RailEdge line, int lane) {
		return line.toPlace - line.side * lane;
	}

	public static List<Integer> freePlaces(RailNetwork network, int nodeId) {
		List<Integer> used = network.edges.stream()
			.filter(line -> line.kind == EdgeKind.MAIN && line.status != EdgeStatus.ABANDONED)
			.flatMap(line -> IntStream.range(0, line.tracks).boxed().flatMapToInt(lane -> places(line, lane, nodeId)).boxed())
			.toList();
		return IntStream.range(0, PLACES).boxed().filter(place -> !used.contains(place)).toList();
	}

	private static IntStream places(RailEdge line, int lane, int nodeId) {
		return IntStream.concat(line.fromNode == nodeId ? IntStream.of(placeAtStart(line, lane)) : IntStream.empty(),
			line.toNode == nodeId ? IntStream.of(placeAtEnd(line, lane)) : IntStream.empty());
	}

	public static boolean crosses(CardinalDir outward, int place, int track, int otherPlace, int otherTrack) {
		Vec3d right = right(outward);
		int order = (int) (right.x() + right.z());
		return (place - otherPlace) * order * (track - otherTrack) <= 0;
	}

	private static Vec3d right(CardinalDir outward) {
		return outward.vector().cross(Vec3d.UP);
	}
}
