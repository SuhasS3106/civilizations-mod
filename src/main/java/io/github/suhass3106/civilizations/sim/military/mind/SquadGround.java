package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public interface SquadGround {
	boolean canStand(Vec3d place);

	boolean narrow(Vec3d place);

	double height(Vec3d place);

	default boolean hides(Vec3d place, Vec3d danger, double height) {
		return false;
	}
}
