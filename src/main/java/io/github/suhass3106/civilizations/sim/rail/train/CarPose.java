package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.rail.RouteChain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record CarPose(Vec3d position, float yaw, float pitch) {
	public static CarPose of(RouteChain chain, double s, double halfWheelbase) {
		Vec3d front = pointAt(chain, s + halfWheelbase);
		Vec3d back = pointAt(chain, s - halfWheelbase);
		Vec3d d = front.subtract(back);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x(), d.z()));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y(), d.horizontalLength()));
		return new CarPose(front.lerp(back, 0.5), yaw, pitch);
	}

	public static Vec3d pointAt(RouteChain chain, double s) {
		if (s < 0) {
			return chain.sampleAt(0).add(chain.tangentAt(0).normalize().scale(s));
		}
		if (s > chain.length()) {
			double end = chain.length();
			return chain.sampleAt(end).add(chain.tangentAt(end).normalize().scale(s - end));
		}
		return chain.sampleAt(s);
	}

	public Vec3d toWorld(double localX, double up, double localZ) {
		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);
		Vec3d forward = new Vec3d(-Math.sin(yawRad) * Math.cos(pitchRad), -Math.sin(pitchRad),
			Math.cos(yawRad) * Math.cos(pitchRad));
		Vec3d right = new Vec3d(-Math.cos(yawRad), 0, -Math.sin(yawRad));
		Vec3d upward = right.cross(forward);
		return position.add(forward.scale(localX)).add(upward.scale(up)).add(right.scale(localZ));
	}
}
