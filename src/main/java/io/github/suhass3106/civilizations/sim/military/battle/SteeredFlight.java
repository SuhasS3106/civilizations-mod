package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record SteeredFlight(Vec3d place, Vec3d nose, Vec3d speed, double pace, double fuel) {
	public static final double SLOWEST = 2.5;
	public static final double FASTEST = 6.0;
	public static final double MIDDLE = 4.25;
	public static final double FULL = 240.0;
	public static final double PACE_STEP = 0.1;
	private static final double TURN_PRODUCT = 7.5;
	private static final double PATH_FOLLOW = 0.2;
	private static final double GRAVITY = 0.05;
	private static final double EPSILON = 1.0E-9;

	public static SteeredFlight launch(Vec3d from, Vec3d way) {
		Vec3d dir = way.length() > EPSILON ? way.normalize() : new Vec3d(0, 0, 1);
		return new SteeredFlight(from, dir, dir.scale(MIDDLE), MIDDLE, FULL);
	}

	public SteeredFlight next(Vec3d wantedWay, int lever) {
		if (!hasFuel()) {
			Vec3d nextSpeed = new Vec3d(speed.x(), speed.y() - GRAVITY, speed.z());
			Vec3d nextNose = nextSpeed.length() > EPSILON ? nextSpeed.normalize() : nose;
			return new SteeredFlight(place.add(nextSpeed), nextNose, nextSpeed, nextSpeed.length(), 0);
		}
		double nextPace = Math.clamp(pace + Math.clamp(lever, -1, 1) * PACE_STEP, SLOWEST, FASTEST);
		double maxTurnRad = Math.toRadians(TURN_PRODUCT / nextPace);
		Vec3d wanted = wantedWay != null && wantedWay.length() > EPSILON ? wantedWay.normalize() : nose;
		Vec3d nextNose = turnToward(nose, wanted, maxTurnRad);
		Vec3d currentDir = speed.length() > EPSILON ? speed.normalize() : nose;
		Vec3d blended = currentDir.add(nextNose.subtract(currentDir).scale(PATH_FOLLOW));
		Vec3d nextDir = blended.length() > EPSILON ? blended.normalize() : nextNose;
		Vec3d nextSpeed = nextDir.scale(nextPace);
		double ratio = nextPace / MIDDLE;
		double nextFuel = Math.max(0.0, fuel - ratio * ratio);
		return new SteeredFlight(place.add(nextSpeed), nextNose, nextSpeed, nextPace, nextFuel);
	}

	public boolean hasFuel() {
		return fuel > 0.0;
	}

	public double fuelShare() {
		return Math.clamp(fuel / FULL, 0.0, 1.0);
	}

	private static Vec3d turnToward(Vec3d from, Vec3d to, double maxRadians) {
		double dot = Math.clamp(from.dot(to), -1.0, 1.0);
		double angle = Math.acos(dot);
		if (angle <= maxRadians || angle < EPSILON) {
			return to;
		}
		Vec3d perp = to.subtract(from.scale(dot));
		if (perp.length() < EPSILON) {
			Vec3d fallback = Math.abs(from.y()) < 0.9 ? new Vec3d(0, 1, 0) : new Vec3d(1, 0, 0);
			perp = fallback.subtract(from.scale(from.dot(fallback)));
		}
		Vec3d ortho = perp.normalize();
		return from.scale(Math.cos(maxRadians)).add(ortho.scale(Math.sin(maxRadians))).normalize();
	}
}
