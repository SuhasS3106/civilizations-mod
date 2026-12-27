package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

final class Heading {
	private static final double ROLLS_OUT = 0.5;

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
			? approach(speed, 0, profile.braking())
			: approach(speed, target, profile.acceleration());
	}

	static double nextSpeedOnLand(double speed, double target, MovementProfile profile, boolean brake) {
		if (brake || speed * target < 0) {
			return approach(speed, 0, profile.braking());
		}
		boolean rollsOut = Math.abs(target) < Math.abs(speed);
		return approach(speed, target, rollsOut ? profile.braking() * ROLLS_OUT : profile.acceleration());
	}
}
