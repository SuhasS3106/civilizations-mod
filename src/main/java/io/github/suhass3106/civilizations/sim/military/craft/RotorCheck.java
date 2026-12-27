package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class RotorCheck {
	private static final double TOLERANCE = 1.05;
	private static final double SLACK = 0.05;
	private static final double HALF_TURN = 180;
	private static final double DEGREES_SLACK = 0.5;
	private static final double MOST_DEGREES = 30;

	private RotorCheck() {
	}

	public static boolean accepts(CraftMotion before, CraftMotion after, PilotLimits limits) {
		double fastest = Math.max(before.speed(), Math.hypot(limits.maxSpeed(), RotorMovement.FASTEST_LIFT));
		Vec3d way = after.position().subtract(before.position());
		return isFinite(after)
			&& Math.abs(after.yaw()) <= HALF_TURN
			&& Math.abs(after.pitch()) <= RotorStick.STEEPEST + DEGREES_SLACK
			&& Math.abs(after.roll()) <= RotorStick.MOST_ROLL + DEGREES_SLACK
			&& after.speed() >= 0 && after.speed() <= fastest
			&& after.speed() - before.speed() <= RotorMovement.PUSH_PER_TICK * 2 + SLACK
			&& way.horizontalLength() <= fastest * TOLERANCE + SLACK
			&& way.y() <= RotorMovement.FASTEST_LIFT + RotorMovement.HIGHEST_STEP + SLACK
			&& way.y() >= -fastest * TOLERANCE - SLACK
			&& Attitude.of(before).degreesTo(Attitude.of(after)) <= MOST_DEGREES;
	}

	private static boolean isFinite(CraftMotion motion) {
		return Double.isFinite(motion.position().length()) && Double.isFinite(motion.yaw())
			&& Double.isFinite(motion.pitch()) && Double.isFinite(motion.roll()) && Double.isFinite(motion.speed());
	}
}
