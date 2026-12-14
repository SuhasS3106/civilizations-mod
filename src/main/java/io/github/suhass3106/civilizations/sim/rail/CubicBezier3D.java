package io.github.suhass3106.civilizations.sim.rail;

public record CubicBezier3D(Vec3d p0, Vec3d p1, Vec3d p2, Vec3d p3) {
	public static CubicBezier3D line(Vec3d from, Vec3d to) {
		return new CubicBezier3D(from, from.lerp(to, 1.0 / 3), from.lerp(to, 2.0 / 3), to);
	}

	public Vec3d point(double t) {
		double u = 1 - t;
		return p0.scale(u * u * u)
			.add(p1.scale(3 * u * u * t))
			.add(p2.scale(3 * u * t * t))
			.add(p3.scale(t * t * t));
	}

	public Vec3d derivative(double t) {
		double u = 1 - t;
		return p1.subtract(p0).scale(3 * u * u)
			.add(p2.subtract(p1).scale(6 * u * t))
			.add(p3.subtract(p2).scale(3 * t * t));
	}
}
