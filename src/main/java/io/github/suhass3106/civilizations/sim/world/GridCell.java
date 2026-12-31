package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public interface GridCell {
	int x();

	int z();

	default double distance(GridCell other) {
		return Vec3d.horizontalDistance(x(), z(), other.x(), other.z());
	}
}
