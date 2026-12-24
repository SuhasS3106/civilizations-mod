package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

final class Heading {
	static final double BRAKE_STRENGTH = 4;

	private Heading() {
	}

	static Vec3d forward(double yaw, double pitch) {
		double yawRadians = Math.toRadians(yaw);
		double pitchRadians = Math.toRadians(pitch);
		double level = Math.cos(pitchRadians);
		return new Vec3d(-Math.sin(yawRadians) * level, -Math.sin(pitchRadians), Math.cos(yawRadians) * level);
	}

	static double wrap(double degrees) {
		return degrees - 360 * Math.floor((degrees + 180) / 360);
	}

	static double approach(double now, double target, double change) {
		return now + Math.clamp(target - now, -change, change);
	}

	static double nextSpeed(double speed, double target, MovementProfile profile, boolean brake) {
		return brake
			? approach(speed, 0, BRAKE_STRENGTH * profile.acceleration())
			: approach(speed, target, profile.acceleration());
	}
}
