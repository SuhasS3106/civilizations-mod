package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public interface SquadGround {
	boolean canStand(Vec3d place);

	boolean narrow(Vec3d place);

	double height(Vec3d place);

	default Optional<Vec3d> cover(Vec3d from, Vec3d enemy) {
		return Optional.empty();
	}
}
