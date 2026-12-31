package io.github.suhass3106.civilizations.sim.rail;

public record Vec3d(double x, double y, double z) {
	public static final Vec3d ZERO = new Vec3d(0, 0, 0);
	public static final Vec3d UP = new Vec3d(0, 1, 0);

	public Vec3d add(Vec3d o) {
		return new Vec3d(x + o.x, y + o.y, z + o.z);
	}

	public Vec3d subtract(Vec3d o) {
		return new Vec3d(x - o.x, y - o.y, z - o.z);
	}

	public Vec3d scale(double f) {
		return new Vec3d(x * f, y * f, z * f);
	}

	public double dot(Vec3d o) {
		return x * o.x + y * o.y + z * o.z;
	}

	public Vec3d cross(Vec3d o) {
		return new Vec3d(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
	}

	public double length() {
		return Math.sqrt(dot(this));
	}

	public Vec3d flat() {
		return new Vec3d(x, 0, z);
	}

	public double horizontalLength() {
		return Math.sqrt(x * x + z * z);
	}

	public double horizontalDistance(Vec3d other) {
		return subtract(other).horizontalLength();
	}

	public static double horizontalDistance(double fromX, double fromZ, double toX, double toZ) {
		return Math.hypot(toX - fromX, toZ - fromZ);
	}

	public double yawTo(Vec3d to) {
		return Math.toDegrees(Math.atan2(x - to.x, to.z - z));
	}

	public Vec3d normalize() {
		double length = length();
		return length == 0 ? ZERO : scale(1 / length);
	}

	public Vec3d lerp(Vec3d to, double t) {
		return add(to.subtract(this).scale(t));
	}
}
