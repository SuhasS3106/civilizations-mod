package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class PilotCrash {
	private static final double CHUNK = 16;

	private PilotCrash() {
	}

	public static double impact(CraftKind kind, CraftMotion before, Vec3d lastWay, CraftMotion after,
			MotionGround ground) {
		if (PilotMovement.isOnGround(before.position(), ground)) {
			return 0;
		}
		if (PilotMovement.isOnGround(after.position(), ground)) {
			return Math.max(0, Math.max(-lastWay.y(), before.position().y() - after.position().y()));
		}
		if (kind == CraftKind.WING) {
			return after.speed() == 0 ? before.speed() : 0;
		}
		return isStoppedByAWall(before, lastWay, after, ground) ? lastWay.horizontalLength() : 0;
	}

	private static boolean isStoppedByAWall(CraftMotion before, Vec3d lastWay, CraftMotion after, MotionGround ground) {
		Vec3d ahead = before.position().add(lastWay);
		double way = after.position().subtract(before.position()).horizontalLength();
		return way < lastWay.horizontalLength() / 2
			&& ground.ready((int) Math.floor(ahead.x() / CHUNK), (int) Math.floor(ahead.z() / CHUNK))
			&& ground.height(ahead.x(), ahead.z()) - after.position().y() > RotorMovement.HIGHEST_STEP / 2;
	}
}
