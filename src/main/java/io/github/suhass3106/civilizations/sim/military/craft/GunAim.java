package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record GunAim(double yaw, double pitch) {
	public static final GunAim AHEAD = new GunAim(0, 0);

	public static GunAim along(Vec3d way) {
		return new GunAim(Math.toDegrees(Math.atan2(-way.x(), way.z())),
			-Math.toDegrees(Math.atan2(way.y(), way.horizontalLength())));
	}

	public Vec3d way() {
		return Heading.forward(yaw, pitch);
	}

	public GunAim turned(double yawChange) {
		return new GunAim(Heading.wrap(yaw + yawChange), pitch);
	}

	public GunAim towards(GunAim wanted, double degrees) {
		return new GunAim(Heading.wrap(yaw + Math.clamp(Heading.wrap(wanted.yaw - yaw), -degrees, degrees)),
			Heading.approach(pitch, wanted.pitch, degrees));
	}

	public GunAim missedBy(GunAim wanted) {
		return new GunAim(Heading.wrap(yaw - wanted.yaw), pitch - wanted.pitch);
	}

	public Vec3d applyTo(Vec3d velocity) {
		GunAim now = along(velocity);
		return new GunAim(now.yaw + yaw, now.pitch + pitch).way().scale(velocity.length());
	}

	public boolean isWithin(double degrees) {
		return Math.abs(Heading.wrap(yaw)) <= degrees;
	}
}
