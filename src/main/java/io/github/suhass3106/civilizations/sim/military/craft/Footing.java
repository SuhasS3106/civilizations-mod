package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

record Footing(double height, double pitch, double roll) {
	private static final double SAMPLE = 1;

	static Footing under(Vec3d at, double yaw, double length, double width, double maxSlope, MotionGround ground) {
		double middle = ground.height(at.x(), at.z());
		if (length <= 0 || width <= 0) {
			return new Footing(middle, 0, 0);
		}
		Vec3d ahead = Heading.forward(yaw, 0);
		Vec3d right = Heading.forward(yaw + 90, 0);
		double front = reached(at, ahead, length / 2, maxSlope, ground);
		double back = reached(at, ahead.scale(-1), length / 2, maxSlope, ground);
		double rightSide = reached(at, right, width / 2, maxSlope, ground);
		double leftSide = reached(at, right.scale(-1), width / 2, maxSlope, ground);
		return new Footing(Math.max(middle, (front + back) / 2),
			-Math.toDegrees(Math.atan2(front - back, length)), Math.toDegrees(Math.atan2(leftSide - rightSide, width)));
	}

	private static double reached(Vec3d at, Vec3d way, double distance, double maxSlope, MotionGround ground) {
		double height = ground.height(at.x(), at.z());
		int samples = (int) Math.ceil(distance / SAMPLE);
		for (int i = 1; i <= samples; i++) {
			Vec3d place = at.add(way.scale(distance * i / samples));
			double next = ground.height(place.x(), place.z());
			if (Math.abs(next - height) > maxSlope) {
				return height;
			}
			height = next;
		}
		return height;
	}
}
