package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Grid {
	private Grid() {
	}

	public static long keyAt(Vec3d place, int size) {
		return IntPair.key(cell(place.x(), size), cell(place.z(), size));
	}

	public static int cell(double block, int size) {
		return Math.floorDiv((int) Math.floor(block), size);
	}
}
