package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class WingMovement implements Movement {
	static final double CEILING = 400;
	static final double STEEPEST = 60;
	static final double FALL_PER_TICK = 0.5;
	private static final double CIRCLE_RADIUS = 14;
	private static final double SLOW_DOWN_DISTANCE = 32;
	private static final int CHUNKS_AHEAD = 4;
	private static final int CHUNKS_TO_TURN = 3;
	private static final double CHUNK = 16;
	private static final double SAMPLE = 0.25;
	private static final double ON_GROUND = 0.01;
	private static final double WHEEL_DROP = 1;
	public static final double TAXI_SPEED = 0.25;
	private static final double BANK = 45;
	private static final double BANK_PER_TICK = 4;

	private record Path(Vec3d end, boolean blocked) {
	}

	@Override
	public CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		boolean grounded = onGround(now.position(), ground);
		boolean flying = !grounded && now.speed() >= profile.minSpeed();
		boolean circling = flying && mustCircle(now, control, ground);
		double speed = speed(now, control, profile, ground, flying);
		double turn = circling ? circleDegrees(profile) : steering(now, control, profile);
		double yaw = Heading.wrap(now.yaw() + turn);
		double pitch = pitch(now, control, profile, circling, speed);
		double roll = Heading.approach(now.roll(), BANK * Math.clamp(turn / profile.turnDegrees(), -1.0, 1.0), BANK_PER_TICK);
		Path path = travel(now.position(), Heading.forward(yaw, pitch), speed, grounded, profile, ground);
		if (path.blocked()) {
			return new CraftMotion(fallen(path.end(), ground), yaw, 0, 0, 0);
		}
		Vec3d end = !grounded && speed < profile.minSpeed() ? fallen(path.end(), ground) : path.end();
		return new CraftMotion(end, yaw, pitch, grounded ? 0 : roll, speed);
	}

	public static boolean waitsForLand(CraftMotion motion, CraftControl control, MovementProfile profile, MotionGround ground) {
		return !onGround(motion.position(), ground) && motion.speed() >= profile.minSpeed()
			&& mustCircle(motion, control, ground);
	}

	static double circleDegrees(MovementProfile profile) {
		return Math.max(profile.turnDegrees(), Math.toDegrees(profile.minSpeed() / CIRCLE_RADIUS));
	}

	private static double speed(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground,
			boolean flying) {
		double target = Math.max(0, control.power()) * profile.maxSpeed();
		if (!flying) {
			if (control.power() > 0 && control.power() < 0.4) {
				target = Math.min(target, TAXI_SPEED);
			}
			return Heading.nextSpeed(now.speed(), target, profile, control.brake());
		}
		double slowest = profile.minSpeed();
		if (landIsMissing(now.position(), now.yaw(), CHUNKS_AHEAD, ground)) {
			return Math.max(slowest, now.speed() - slowDown(profile));
		}
		return Math.max(slowest, Heading.nextSpeed(now.speed(), Math.max(slowest, target), profile, control.brake()));
	}

	private static double slowDown(MovementProfile profile) {
		double fast = profile.maxSpeed();
		double slow = profile.minSpeed();
		return (fast * fast - slow * slow) / (2 * SLOW_DOWN_DISTANCE);
	}

	private static double steering(CraftMotion now, CraftControl control, MovementProfile profile) {
		double limit = profile.turnDegrees();
		return Math.clamp(Heading.wrap(control.noseYaw() - now.yaw()) + control.turn() * limit, -limit, limit);
	}

	private static double pitch(CraftMotion now, CraftControl control, MovementProfile profile, boolean circling,
			double speed) {
		double wanted = circling || speed < profile.minSpeed() ? 0 : Math.clamp(control.nosePitch(), -STEEPEST, STEEPEST);
		return Heading.approach(now.pitch(), wanted, profile.turnDegrees());
	}

	private static boolean mustCircle(CraftMotion now, CraftControl control, MotionGround ground) {
		return landIsMissing(now.position(), now.yaw(), CHUNKS_TO_TURN, ground)
			|| landIsMissing(now.position(), control.noseYaw(), CHUNKS_TO_TURN, ground);
	}

	private static boolean landIsMissing(Vec3d from, double yaw, int chunks, MotionGround ground) {
		Vec3d forward = Heading.forward(yaw, 0);
		for (int i = 1; i <= chunks; i++) {
			Vec3d ahead = from.add(forward.scale(i * CHUNK));
			if (!ground.ready(chunk(ahead.x()), chunk(ahead.z()))) {
				return true;
			}
		}
		return false;
	}

	private static int chunk(double block) {
		return (int) Math.floor(block / CHUNK);
	}

	private static boolean onGround(Vec3d at, MotionGround ground) {
		return at.y() - ground.height(at.x(), at.z()) <= ON_GROUND;
	}

	private static Path travel(Vec3d from, Vec3d forward, double speed, boolean grounded, MovementProfile profile,
			MotionGround ground) {
		int samples = (int) Math.ceil(speed / SAMPLE);
		Vec3d at = from;
		for (int i = 0; i < samples; i++) {
			Vec3d next = at.add(forward.scale(speed / samples));
			double floor = ground.height(next.x(), next.z());
			if (floor - next.y() > profile.maxSlope() * SAMPLE + ON_GROUND) {
				return new Path(at, true);
			}
			boolean rolls = grounded && forward.y() <= 0 && next.y() - floor <= WHEEL_DROP;
			double y = rolls ? floor : Math.max(floor, next.y());
			at = new Vec3d(next.x(), Math.min(CEILING, y), next.z());
		}
		return new Path(at, false);
	}

	private static Vec3d fallen(Vec3d at, MotionGround ground) {
		return new Vec3d(at.x(), Math.max(ground.height(at.x(), at.z()), at.y() - FALL_PER_TICK), at.z());
	}
}
