package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class RotorMovement {
	static final double FASTEST_LIFT = 0.45;
	static final double HIGHEST_STEP = 1;
	static final double PUSH_PER_TICK = 0.03;
	private static final double SKID_BRAKES = 0.05;
	private static final double SINKS_WITHOUT_POWER = 0.25;
	private static final double FULL_SPEED_TILT = Math.sin(Math.toRadians(25));
	private static final double CHUNK = 16;

	private RotorMovement() {
	}

	public static Flight step(Flight now, Attitude next, double lift, PilotLimits limits, MotionGround ground) {
		boolean grounded = PilotMovement.isOnGround(now.position(), ground);
		Vec3d velocity = now.path().scale(now.speed());
		double wantedClimb = isPowered(limits) ? Math.clamp(lift, -1, 1) * FASTEST_LIFT : -SINKS_WITHOUT_POWER;
		double climb = Heading.approach(velocity.y(), wantedClimb, PUSH_PER_TICK);
		Vec3d flat = towards(new Vec3d(velocity.x(), 0, velocity.z()), grounded ? Vec3d.ZERO : wanted(next, limits),
			grounded ? SKID_BRAKES : PUSH_PER_TICK);
		double height = now.position().y() + climb;
		if (isBlocked(now.position().add(flat), height, ground)) {
			flat = Vec3d.ZERO;
		}
		Vec3d place = now.position().add(flat);
		double floor = ground.height(place.x(), place.z());
		double y = Math.min(WingMovement.CEILING, Math.max(floor, height));
		Vec3d after = flat.add(new Vec3d(0, y > height ? 0 : climb, 0));
		Vec3d path = after.length() > 0 ? after.normalize() : next.nose();
		return new Flight(new Vec3d(place.x(), y, place.z()), next, path, after.length());
	}

	static boolean isPowered(PilotLimits limits) {
		return limits.hasFuel() && limits.maxSpeed() > 0;
	}

	private static Vec3d wanted(Attitude attitude, PilotLimits limits) {
		Vec3d tilt = new Vec3d(attitude.up().x(), 0, attitude.up().z());
		double share = Math.min(1, tilt.length() / FULL_SPEED_TILT);
		return tilt.normalize().scale(share * limits.maxSpeed());
	}

	private static Vec3d towards(Vec3d now, Vec3d wanted, double change) {
		Vec3d way = wanted.subtract(now);
		return way.length() <= change ? wanted : now.add(way.normalize().scale(change));
	}

	private static boolean isBlocked(Vec3d place, double height, MotionGround ground) {
		return !ground.ready((int) Math.floor(place.x() / CHUNK), (int) Math.floor(place.z() / CHUNK))
			|| ground.height(place.x(), place.z()) - height > HIGHEST_STEP;
	}
}
