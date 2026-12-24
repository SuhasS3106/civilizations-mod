package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class LandingHelp {
	private static final double BOX_HEIGHT = 8;
	private static final double BOX_LENGTH = 48;
	private static final double SAMPLE = 8;
	private static final double UNEVEN = 1;
	private static final double SAFE_SPEED = 1.25;
	private static final double SAFE_ANGLE = 25;
	private static final double SOFT_ANGLE = 6;
	private static final double ON_GROUND = 0.01;

	private LandingHelp() {
	}

	public static CraftControl guide(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		return isLanding(now, control, profile, ground)
			? new CraftControl(0, control.turn(), control.noseYaw(), Math.min(control.nosePitch(), SOFT_ANGLE), control.brake())
			: control;
	}

	public static boolean isLanding(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		Vec3d at = now.position();
		double height = at.y() - ground.height(at.x(), at.z());
		return height > ON_GROUND && height <= BOX_HEIGHT
			&& now.speed() <= profile.minSpeed() * SAFE_SPEED
			&& control.nosePitch() > 0 && control.nosePitch() <= SAFE_ANGLE
			&& isEven(at, now.yaw(), ground);
	}

	private static boolean isEven(Vec3d at, double yaw, MotionGround ground) {
		double below = ground.height(at.x(), at.z());
		Vec3d forward = Heading.forward(yaw, 0);
		for (double along = SAMPLE; along <= BOX_LENGTH; along += SAMPLE) {
			Vec3d ahead = at.add(forward.scale(along));
			if (Math.abs(ground.height(ahead.x(), ahead.z()) - below) > UNEVEN) {
				return false;
			}
		}
		return true;
	}
}
