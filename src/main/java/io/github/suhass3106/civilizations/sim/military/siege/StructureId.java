package io.github.suhass3106.civilizations.sim.military.siege;

import java.util.Comparator;

public record StructureId(int villageId, Part part, int number) implements Comparable<StructureId> {
	private static final Comparator<StructureId> ORDER = Comparator.comparingInt(StructureId::villageId)
		.thenComparing(StructureId::part).thenComparingInt(StructureId::number);

	public enum Part {
		BUILDING,
		WALL
	}

	public static StructureId building(int villageId, int buildingId) {
		return new StructureId(villageId, Part.BUILDING, buildingId);
	}

	public static StructureId wall(int villageId, int section) {
		return new StructureId(villageId, Part.WALL, section);
	}

	@Override
	public int compareTo(StructureId other) {
		return ORDER.compare(this, other);
	}
}
