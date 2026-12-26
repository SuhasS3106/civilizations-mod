package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record Strip(Vec3d start, Vec3d end) {
	public double length() {
		return Math.hypot(end.x() - start.x(), end.z() - start.z());
	}

	public double yaw() {
		return Math.toDegrees(Math.atan2(start.x() - end.x(), end.z() - start.z()));
	}

	private boolean isAPad() {
		return length() == 0;
	}

	double along(Vec3d at) {
		return isAPad() ? 0 : ((at.x() - start.x()) * (end.x() - start.x()) + (at.z() - start.z()) * (end.z() - start.z())) / length();
	}

	double aside(Vec3d at) {
		return Math.abs((at.x() - start.x()) * (end.z() - start.z()) - (at.z() - start.z()) * (end.x() - start.x()))
			/ length();
	}

	Vec3d point(double along, double height) {
		double share = isAPad() ? 0 : along / length();
		return new Vec3d(start.x() + (end.x() - start.x()) * share, start.y() + height,
			start.z() + (end.z() - start.z()) * share);
	}
}
