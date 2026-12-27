package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record Attitude(Vec3d nose, Vec3d up) {
	private static final Vec3d DOWN = new Vec3d(0, -1, 0);
	private static final double STRAIGHT = 1.0E-6;

	public static Attitude of(double yaw, double pitch, double roll) {
		Vec3d nose = Heading.forward(yaw, pitch);
		Vec3d right = levelRight(yaw);
		double radians = Math.toRadians(roll);
		Vec3d up = right.cross(nose).scale(Math.cos(radians)).add(right.scale(Math.sin(radians)));
		return new Attitude(nose, up);
	}

	public static Attitude of(CraftMotion motion) {
		return of(motion.yaw(), motion.pitch(), motion.roll());
	}

	public double yaw() {
		return Math.toDegrees(Math.atan2(-nose.x(), nose.z()));
	}

	public double pitch() {
		return -Math.toDegrees(Math.asin(Math.clamp(nose.y(), -1, 1)));
	}

	public double roll() {
		Vec3d right = levelRight(yaw());
		return Math.toDegrees(Math.atan2(up.dot(right), up.dot(right.cross(nose))));
	}

	public Vec3d right() {
		return nose.cross(up);
	}

	public Vec3d local(Vec3d way) {
		return new Vec3d(-way.dot(right()), way.dot(up), way.dot(nose));
	}

	public Vec3d world(Vec3d local) {
		return right().scale(-local.x()).add(up.scale(local.y())).add(nose.scale(local.z()));
	}

	Attitude pitchUp(double degrees) {
		return turned(right(), degrees);
	}

	Attitude rollRight(double degrees) {
		return turned(nose, degrees);
	}

	Attitude yawRight(double degrees) {
		return turned(up, -degrees);
	}

	Attitude turnRight(double degrees) {
		return turned(Vec3d.UP, -degrees);
	}

	Attitude tipDown(double degrees) {
		double angle = Math.toDegrees(Math.acos(Math.clamp(nose.dot(DOWN), -1, 1)));
		Vec3d axis = nose.cross(DOWN);
		return turned(axis.length() < STRAIGHT ? right() : axis.normalize(), Math.min(angle, degrees));
	}

	public double degreesTo(Attitude other) {
		return Math.toDegrees(Math.acos(Math.clamp(nose.dot(other.nose), -1, 1)));
	}

	private Attitude turned(Vec3d axis, double degrees) {
		Vec3d newNose = around(nose, axis, degrees).normalize();
		Vec3d newUp = around(up, axis, degrees);
		return new Attitude(newNose, newUp.subtract(newNose.scale(newUp.dot(newNose))).normalize());
	}

	private static Vec3d around(Vec3d vector, Vec3d axis, double degrees) {
		double cos = Math.cos(Math.toRadians(degrees));
		double sin = Math.sin(Math.toRadians(degrees));
		return vector.scale(cos).add(axis.cross(vector).scale(sin)).add(axis.scale(axis.dot(vector) * (1 - cos)));
	}

	private static Vec3d levelRight(double yaw) {
		double radians = Math.toRadians(yaw);
		return new Vec3d(-Math.cos(radians), 0, -Math.sin(radians));
	}
}
