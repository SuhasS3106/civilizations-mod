package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class TetherMovement implements Movement {
	public static final double ROPE = 48;

	@Override
	public CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		Vec3d at = now.position();
		double floor = ground.height(at.x(), at.z());
		double climb = -Math.sin(Math.toRadians(Math.clamp(control.nosePitch(), -90.0, 90.0))) * profile.maxSpeed();
		double height = Math.clamp(at.y() + climb, floor, floor + ROPE);
		double limit = height - floor <= 0 ? 0 : profile.turnDegrees();
		double turn = Math.clamp(control.turn() * limit, -limit, limit);
		return new CraftMotion(new Vec3d(at.x(), height, at.z()), Heading.wrap(now.yaw() + turn), 0, 0, 0);
	}
}
