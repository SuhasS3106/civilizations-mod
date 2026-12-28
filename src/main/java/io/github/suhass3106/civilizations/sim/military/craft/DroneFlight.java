package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class DroneFlight {
	private static final double CRUISE_SPEED = 0.6;
	private static final double VERTICAL_SPEED = 0.4;
	private static final double CLEARANCE = 8.0;
	private static final double LOOK_AHEAD = 6.0;
	private static final double ARRIVED_HORIZONTAL = 0.4;
	private static final double ARRIVED_TOTAL = 0.45;

	private DroneFlight() {
	}

	public static CraftMotion back(CraftMotion now, Vec3d start, MotionGround ground) {
		Vec3d pos = now.position();
		double dx = start.x() - pos.x();
		double dz = start.z() - pos.z();
		double horizontal = Math.hypot(dx, dz);
		double dy = start.y() - pos.y();
		double total = Math.hypot(horizontal, dy);
		if (total <= ARRIVED_TOTAL) {
			return new CraftMotion(start, now.yaw(), 0, 0, 0);
		}
		double yaw = horizontal > 1.0e-4 ? Math.toDegrees(Math.atan2(-dx, dz)) : now.yaw();
		if (horizontal <= ARRIVED_HORIZONTAL) {
			double stepY = Math.clamp(dy, -VERTICAL_SPEED, VERTICAL_SPEED);
			Vec3d next = new Vec3d(start.x(), pos.y() + stepY, start.z());
			double left = Math.abs(start.y() - next.y());
			return new CraftMotion(left <= ARRIVED_TOTAL ? start : next, yaw, 0, 0, left <= ARRIVED_TOTAL ? 0 : Math.abs(stepY));
		}
		double ux = dx / horizontal;
		double uz = dz / horizontal;
		double floorHere = ground.height(pos.x(), pos.z());
		double aheadDist = Math.min(LOOK_AHEAD, horizontal);
		double floorAhead = ground.height(pos.x() + ux * aheadDist, pos.z() + uz * aheadDist);
		double floorMid = ground.height(pos.x() + ux * aheadDist * 0.5, pos.z() + uz * aheadDist * 0.5);
		double safeY = Math.max(Math.max(floorHere, Math.max(floorMid, floorAhead)) + CLEARANCE, start.y());
		double climb = safeY - pos.y();
		double stepY = Math.clamp(climb, -VERTICAL_SPEED, VERTICAL_SPEED);
		double nextY = pos.y() + stepY;
		boolean climbingForHill = nextY < floorAhead + CLEARANCE - 0.5 || pos.y() < floorHere + CLEARANCE - 0.5;
		double moveHorizontal = climbingForHill ? Math.min(horizontal, CRUISE_SPEED * 0.25) : Math.min(horizontal, CRUISE_SPEED);
		Vec3d next = new Vec3d(pos.x() + ux * moveHorizontal, nextY, pos.z() + uz * moveHorizontal);
		double speed = Math.hypot(moveHorizontal, stepY);
		return new CraftMotion(next, yaw, 0, 0, speed);
	}
}
