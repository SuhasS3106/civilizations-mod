package io.github.suhass3106.civilizations.sim.construction;

import java.util.Objects;

public final class ConstructionJob {
	public enum Type {
		BUILD,
		UPGRADE,
		DEMOLISH
	}

	public final int id;
	public final int buildingId;
	public final Type type;

	public ConstructionJob(int id, int buildingId, Type type) {
		this.id = id;
		this.buildingId = buildingId;
		this.type = type;
	}

	public ConstructionJob copy() {
		return new ConstructionJob(id, buildingId, type);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ConstructionJob j && id == j.id && buildingId == j.buildingId && type == j.type;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, buildingId, type);
	}
}
