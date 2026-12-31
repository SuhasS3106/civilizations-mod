package io.github.suhass3106.civilizations.sim.rail;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

public record Section(int edgeId, int index) implements Comparable<Section> {
	public static final double LENGTH = 256;
	private static final Comparator<Section> ORDER =
		Comparator.comparingInt(Section::edgeId).thenComparingInt(Section::index);

	public static int count(RailEdge edge) {
		return edge.kind == EdgeKind.THROAT ? 1 : Math.max(1, (int) Math.ceil(edge.length() / LENGTH));
	}

	public static List<Section> of(RailEdge edge) {
		return IntStream.range(0, count(edge)).mapToObj(index -> new Section(edge.id, index)).toList();
	}

	public static Section at(RailEdge edge, double distance) {
		int count = count(edge);
		int index = (int) Math.floor(distance * count / edge.length());
		return new Section(edge.id, Math.clamp(index, 0, count - 1));
	}

	public double start(RailEdge edge) {
		return edge.length() * index / count(edge);
	}

	public double end(RailEdge edge) {
		return edge.length() * (index + 1) / count(edge);
	}

	@Override
	public int compareTo(Section other) {
		return ORDER.compare(this, other);
	}
}
