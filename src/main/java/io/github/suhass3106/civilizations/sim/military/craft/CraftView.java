package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record CraftView(Vec3d position, double yaw, boolean leftLoaded, boolean rightLoaded) {
	public static CraftView target(Vec3d position) {
		return new CraftView(position, 0, false, false);
	}

	boolean isLoaded() {
		return leftLoaded || rightLoaded;
	}
}
