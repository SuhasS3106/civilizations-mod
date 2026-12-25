package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Glide {
	public static final double LONGEST = 24;
	private static final double NEAR = 0.02;
	private static final double PART_OF_THE_WAY = 0.1;
	private static final double SLOWEST = 0.03;
	private static final double TURN = 4;
	private static final double CLIMB = 0.6;

	private Glide() {
	}

	public static CraftMotion step(CraftMotion shown, CraftMotion wanted, MotionGround ground) {
		Vec3d way = wanted.position().subtract(shown.position());
		double distance = way.horizontalLength();
		if (distance > LONGEST) {
			Vec3d place = wanted.position();
			return CraftMotion.at(new Vec3d(place.x(), ground.height(place.x(), place.z()), place.z()), wanted.yaw());
		}
		double step = distance < NEAR ? 0 : Math.min(distance, Math.max(SLOWEST, distance * PART_OF_THE_WAY));
		double part = distance < NEAR ? 0 : step / distance;
		double x = shown.position().x() + way.x() * part;
		double z = shown.position().z() + way.z() * part;
		double y = Heading.approach(shown.position().y(), ground.height(x, z), CLIMB);
		double yaw = Heading.wrap(shown.yaw() + Math.clamp(Heading.wrap(wanted.yaw() - shown.yaw()), -TURN, TURN));
		return new CraftMotion(new Vec3d(x, y, z), yaw, 0, 0, step);
	}
}
