package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class HullMovement implements Movement {
	private static final double REVERSE = 0.5;
	private static final double FULL_RUDDER_SPEED = 0.25;

	private final double halfLength;

	public HullMovement(double halfLength) {
		this.halfLength = halfLength;
	}

	@Override
	public CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		double target = control.power() * profile.maxSpeed() * (control.power() < 0 ? REVERSE : 1);
		double speed = Heading.nextSpeed(now.speed(), target, profile, control.brake());
		double yaw = turned(now, control, speed, profile);
		if (runsAground(now.position(), now.yaw(), yaw, profile, ground)) {
			yaw = now.yaw();
		}
		Vec3d to = now.position().add(Heading.forward(yaw, 0).scale(speed));
		double end = Math.signum(speed) * halfLength;
		if (speed != 0 && shallow(to, yaw, end, profile, ground)) {
			return new CraftMotion(now.position(), yaw, 0, 0, 0);
		}
		return new CraftMotion(to, yaw, 0, 0, speed);
	}

	private static double turned(CraftMotion now, CraftControl control, double speed, MovementProfile profile) {
		double rudder = Math.min(1, Math.abs(speed) / (FULL_RUDDER_SPEED * profile.maxSpeed()));
		return Heading.wrap(now.yaw() + control.turn() * profile.turnDegrees() * rudder * (speed < 0 ? -1 : 1));
	}

	private boolean runsAground(Vec3d at, double before, double after, MovementProfile profile, MotionGround ground) {
		return entersShallow(at, before, after, halfLength, profile, ground)
			|| entersShallow(at, before, after, -halfLength, profile, ground);
	}

	private static boolean entersShallow(Vec3d at, double before, double after, double along, MovementProfile profile,
			MotionGround ground) {
		return !shallow(at, before, along, profile, ground) && shallow(at, after, along, profile, ground);
	}

	private static boolean shallow(Vec3d at, double yaw, double along, MovementProfile profile, MotionGround ground) {
		Vec3d end = at.add(Heading.forward(yaw, 0).scale(along));
		return ground.waterDepth(end.x(), end.z()) < profile.waterDepth();
	}
}
