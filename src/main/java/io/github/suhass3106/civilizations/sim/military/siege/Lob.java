package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Lob {
	public static final double GRAVITY = 0.03;
	private static final double DRAG = 0.99;
	private static final int SHORTEST_FLIGHT = 30;
	private static final double TICKS_FOR_A_BLOCK = 0.6;

	private Lob() {
	}

	public static Vec3d velocity(Vec3d from, Vec3d to) {
		Vec3d way = to.subtract(from);
		int ticks = SHORTEST_FLIGHT + (int) Math.round(way.horizontalLength() * TICKS_FOR_A_BLOCK);
		double carried = 0;
		double fall = 0;
		double left = 1;
		for (int tick = 0; tick < ticks; tick++) {
			left *= DRAG;
			carried += left;
			fall += GRAVITY * carried;
		}
		return new Vec3d(way.x() / carried, (way.y() + fall) / carried, way.z() / carried);
	}
}
