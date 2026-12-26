package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Guidance {
	private static final Vec3d EAST = new Vec3d(1, 0, 0);
	private static final double PARALLEL = 1e-6;

	private Guidance() {
	}

	public static Vec3d turn(Vec3d place, Vec3d speed, Vec3d target, double maximumTurn) {
		Vec3d now = speed.normalize();
		Vec3d wanted = target.subtract(place).normalize();
		if (now.equals(Vec3d.ZERO) || wanted.equals(Vec3d.ZERO)) {
			return speed;
		}
		double cosine = Math.clamp(now.dot(wanted), -1, 1);
		if (Math.acos(cosine) <= maximumTurn) {
			return wanted.scale(speed.length());
		}
		Vec3d side = side(now, wanted.subtract(now.scale(cosine)));
		return now.scale(Math.cos(maximumTurn)).add(side.scale(Math.sin(maximumTurn))).scale(speed.length());
	}

	private static Vec3d side(Vec3d now, Vec3d across) {
		if (across.length() > PARALLEL) {
			return across.normalize();
		}
		Vec3d level = now.cross(Vec3d.UP);
		return (level.length() > PARALLEL ? level : EAST).normalize();
	}
}
