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

	public CubicBezier3D splitAt(double t) {
		Vec3d p01 = p0.lerp(p1, t);
		Vec3d p12 = p1.lerp(p2, t);
		Vec3d p23 = p2.lerp(p3, t);
		Vec3d p012 = p01.lerp(p12, t);
		Vec3d p123 = p12.lerp(p23, t);
		return new CubicBezier3D(p0, p01, p012, p012.lerp(p123, t));
	}

	public CubicBezier3D after(double t) {
		CubicBezier3D end = new CubicBezier3D(p3, p2, p1, p0).splitAt(1 - t);
		return new CubicBezier3D(end.p3, end.p2, end.p1, end.p0);
	}

	public Vec3d derivative(double t) {
		double u = 1 - t;
		return p1.subtract(p0).scale(3 * u * u)
			.add(p2.subtract(p1).scale(6 * u * t))
			.add(p3.subtract(p2).scale(3 * t * t));
	}
}
