package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Lob {
	public static final double GRAVITY = 0.03;
	public static final double FLAT_SPEED = 4;
	private static final double DRAG = 0.99;
	private static final int SHORTEST_FLIGHT = 30;
	private static final double TICKS_FOR_A_BLOCK = 0.6;

	private Lob() {
	}

	public static Vec3d velocity(Vec3d from, Vec3d to) {
		Vec3d way = to.subtract(from);
		return velocity(way, SHORTEST_FLIGHT + (int) Math.round(way.horizontalLength() * TICKS_FOR_A_BLOCK));
	}

	public static Vec3d flat(Vec3d from, Vec3d to) {
		Vec3d way = to.subtract(from);
		return velocity(way, Math.max(1, (int) Math.round(way.length() / FLAT_SPEED)));
	}

	public static Vec3d next(Vec3d velocity) {
		return velocity.subtract(new Vec3d(0, GRAVITY, 0)).scale(DRAG);
	}

	private static Vec3d velocity(Vec3d way, int ticks) {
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
