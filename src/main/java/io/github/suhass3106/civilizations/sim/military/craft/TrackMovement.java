package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class TrackMovement implements Movement {
	static final double STEP_HEIGHT_PER_TICK = 0.6;
	private static final double REVERSE = 0.5;
	private static final double LOOK_AHEAD = 1;

	private final double turnGain;
	private double turn;

	public TrackMovement() {
		this(1);
	}

	public TrackMovement(int ticksToFullTurn) {
		turnGain = 1.0 / ticksToFullTurn;
	}

	@Override
	public CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		turn = nextTurn(control.turn());
		double yaw = Heading.wrap(now.yaw() + turn * profile.turnDegrees());
		double target = control.power() * profile.maxSpeed() * (control.power() < 0 ? REVERSE : 1);
		double speed = Heading.nextSpeedOnLand(now.speed(), target, profile, control.brake());
		Vec3d from = now.position();
		Vec3d forward = Heading.forward(yaw, 0);
		if (tooSteep(from, forward.scale(Math.signum(speed) * LOOK_AHEAD), profile, ground)) {
			speed = 0;
		}
		Vec3d to = from.add(forward.scale(speed));
		double y = Heading.approach(from.y(), ground.height(to.x(), to.z()), STEP_HEIGHT_PER_TICK);
		return new CraftMotion(new Vec3d(to.x(), y, to.z()), yaw, 0, 0, speed);
	}

	private double nextTurn(double wanted) {
		double already = turn * wanted > 0 ? Math.abs(turn) : 0;
		return Math.signum(wanted) * Math.min(Math.abs(wanted), already + turnGain);
	}

	private static boolean tooSteep(Vec3d from, Vec3d ahead, MovementProfile profile, MotionGround ground) {
		double rise = ground.height(from.x() + ahead.x(), from.z() + ahead.z()) - ground.height(from.x(), from.z());
		return rise > profile.maxSlope() * LOOK_AHEAD;
	}
}
