package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class PilotCheck {
	private static final double TOLERANCE = 1.05;
	private static final double SLACK = 0.1;
	private static final double STEEPEST_LAND = 1.5;
	private static final double BOOST = 3;
	private static final double MOST_DEGREES = 30;
	private static final double HALF_TURN = 180;
	private static final double QUARTER_TURN = 90;

	private PilotCheck() {
	}

	public static boolean accepts(CraftMotion before, CraftMotion after, PilotLimits limits, boolean boosts,
			boolean grounded) {
		return isFinite(after)
			&& after.speed() >= (grounded ? -PilotMovement.REVERSE_SPEED * TOLERANCE : 0)
			&& Math.abs(after.yaw()) <= HALF_TURN
			&& Math.abs(after.pitch()) <= QUARTER_TURN
			&& Math.abs(after.roll()) <= HALF_TURN
			&& speedIsPossible(before, after, limits, boosts)
			&& distanceIsPossible(before, after, limits, boosts)
			&& Attitude.of(before).degreesTo(Attitude.of(after)) <= MOST_DEGREES;
	}

	private static boolean isFinite(CraftMotion motion) {
		return Double.isFinite(motion.position().length()) && Double.isFinite(motion.yaw())
			&& Double.isFinite(motion.pitch()) && Double.isFinite(motion.roll()) && Double.isFinite(motion.speed());
	}

	private static double fastest(CraftMotion before, PilotLimits limits, boolean boosts) {
		double most = boosts && limits.canBoost() ? limits.boostSpeed() : limits.diveSpeed();
		return Math.max(most, before.speed());
	}

	private static boolean speedIsPossible(CraftMotion before, CraftMotion after, PilotLimits limits, boolean boosts) {
		double power = limits.acceleration() * (boosts && limits.canBoost() ? BOOST : 1) + PilotMovement.GRAVITY;
		return after.speed() <= fastest(before, limits, boosts) + SLACK / 2
			&& after.speed() - Math.max(0, before.speed()) <= power * TOLERANCE + SLACK / 10;
	}

	private static boolean distanceIsPossible(CraftMotion before, CraftMotion after, PilotLimits limits, boolean boosts) {
		Vec3d way = after.position().subtract(before.position());
		double most = fastest(before, limits, boosts) * TOLERANCE + SLACK;
		return way.horizontalLength() <= most
			&& Math.abs(way.y()) <= most * STEEPEST_LAND + PilotMovement.SINK_PER_TICK;
	}
}
