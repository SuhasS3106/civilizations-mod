package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class MotionCheck {
	private static final double TOLERANCE = 1.05;
	private static final double SLACK = 0.05;
	private static final double HALF_TURN = 180;
	private static final double DEGREES_SLACK = 0.1;

	private MotionCheck() {
	}

	public static boolean accepts(CraftMotion before, CraftMotion after, MovementProfile profile, int ticks) {
		return isFinite(after)
			&& Math.abs(after.yaw()) <= HALF_TURN
			&& Math.abs(after.roll()) <= HALF_TURN
			&& distanceIsPossible(before, after, profile, ticks)
			&& speedIsPossible(before, after, profile, ticks)
			&& turnIsPossible(before, after, profile, ticks);
	}

	private static boolean isFinite(CraftMotion motion) {
		return Double.isFinite(motion.position().length()) && Double.isFinite(motion.yaw())
			&& Double.isFinite(motion.pitch()) && Double.isFinite(motion.roll()) && Double.isFinite(motion.speed());
	}

	private static boolean distanceIsPossible(CraftMotion before, CraftMotion after, MovementProfile profile, int ticks) {
		Vec3d way = after.position().subtract(before.position());
		double upOrDown = Math.max(profile.maxSpeed(), TrackMovement.STEP_HEIGHT_PER_TICK);
		return way.horizontalLength() <= limit(profile.maxSpeed(), ticks)
			&& Math.abs(way.y()) <= limit(upOrDown, ticks);
	}

	private static boolean speedIsPossible(CraftMotion before, CraftMotion after, MovementProfile profile, int ticks) {
		double gain = Math.abs(after.speed()) - Math.abs(before.speed());
		return Math.abs(after.speed()) <= profile.maxSpeed() * TOLERANCE
			&& gain <= limit(profile.acceleration(), ticks);
	}

	private static boolean turnIsPossible(CraftMotion before, CraftMotion after, MovementProfile profile, int ticks) {
		double turn = Math.abs(Heading.wrap(after.yaw() - before.yaw()));
		return turn <= WingMovement.circleDegrees(profile) * ticks * TOLERANCE + DEGREES_SLACK
			&& Math.abs(after.pitch()) <= WingMovement.STEEPEST + DEGREES_SLACK;
	}

	private static double limit(double perTick, int ticks) {
		return perTick * ticks * TOLERANCE + SLACK;
	}
}
