package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record CraftMotion(Vec3d position, double yaw, double pitch, double roll, double speed) {
	public static CraftMotion at(Vec3d position, double yaw) {
		return new CraftMotion(position, yaw, 0, 0, 0);
	}

	public Vec3d velocity() {
		return Heading.forward(yaw, pitch).scale(speed);
	}
}
