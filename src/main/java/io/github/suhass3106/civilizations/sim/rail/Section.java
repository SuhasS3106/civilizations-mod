package io.github.suhass3106.civilizations.sim.rail;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public record Section(int edgeId, int lane, int index) implements Comparable<Section> {
	public static final double LENGTH = 256;
	static final int WAY = 1;
	static final int JOINT = -1;
	private static final Comparator<Section> ORDER =
		Comparator.comparingInt(Section::edgeId).thenComparingInt(Section::lane).thenComparingInt(Section::index);

	public static int count(RailEdge edge) {
		return edge.kind == EdgeKind.THROAT ? 1 : Math.max(1, (int) Math.ceil(edge.length() / LENGTH));
	}

	public static List<Section> of(RailEdge edge) {
		return edge.lanes().stream().flatMap(lane -> of(edge, lane).stream()).distinct().toList();
	}

	public static Section joint(RailEdge edge, int index) {
		return new Section(edge.id, JOINT, index);
	}

	public static List<Section> of(RailEdge edge, int lane) {
		return IntStream.range(0, count(edge)).mapToObj(index -> section(edge, lane, index)).toList();
	}

	private static Section section(RailEdge edge, int lane, int index) {
		return new Section(edge.id, edge.kind == EdgeKind.THROAT ? RailEdge.FIRST_TRACK : lane, index);
	}

	public static Section way(RailEdge throat, int place) {
		return new Section(throat.id, place, WAY);
	}

	public static Section at(RailEdge edge, int lane, double distance) {
		if (edge.kind == EdgeKind.THROAT && distance < Gate.endOfWay(edge, lane)) {
			return way(edge, lane);
		}
		int count = count(edge);
		int index = (int) Math.floor(distance * count / edge.spline(lane).length());
		return section(edge, lane, Math.clamp(index, 0, count - 1));
	}

	public double start(RailEdge edge) {
		return edge.spline(lane).length() * index / count(edge);
	}

	public double end(RailEdge edge) {
		return edge.spline(lane).length() * (index + 1) / count(edge);
	}

	@Override
	public int compareTo(Section other) {
		return ORDER.compare(this, other);
	}
}
