package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public final class HullPush {
	private static final double FASTEST = 0.3;
	private static final double SPEED_LEFT = 0.7;

	private HullPush() {
	}

	public static Vec3d apart(CraftShape shape, CraftMotion now, CraftShape other, CraftMotion otherNow) {
		if (!isAtTheSameHeight(shape, now, other, otherNow)) {
			return Vec3d.ZERO;
		}
		Vec3d way = now.position().subtract(otherNow.position());
		Vec3d shortest = Vec3d.ZERO;
		double least = Double.MAX_VALUE;
		for (Vec3d axis : axes(now, otherNow)) {
			double overlap = overlap(shape, now, other, otherNow, axis);
			if (overlap <= 0) {
				return Vec3d.ZERO;
			}
			if (overlap < least) {
				least = overlap;
				shortest = axis.scale(way.dot(axis) < 0 ? -overlap : overlap);
			}
		}
		return shortest;
	}

	static List<Vec3d> axes(CraftMotion now, CraftMotion otherNow) {
		Vec3d ahead = Heading.forward(now.yaw(), 0);
		Vec3d otherAhead = Heading.forward(otherNow.yaw(), 0);
		return List.of(ahead, side(ahead), otherAhead, side(otherAhead));
	}

	static double overlap(CraftShape shape, CraftMotion now, CraftShape other, CraftMotion otherNow, Vec3d axis) {
		double distance = now.position().subtract(otherNow.position()).dot(axis);
		return reach(shape, Heading.forward(now.yaw(), 0), axis) + reach(other, Heading.forward(otherNow.yaw(), 0), axis)
			- Math.abs(distance);
	}

	public static Vec3d on(CraftShape shape, CraftMotion now, CraftShape other, CraftMotion otherNow) {
		Vec3d apart = apart(shape, now, other, otherNow);
		Vec3d limited = apart.length() > FASTEST ? apart.normalize().scale(FASTEST) : apart;
		return limited.scale(shareOf(shape, other));
	}

	public static double shareOf(CraftShape shape, CraftShape other) {
		if (!moves(other)) {
			return 1;
		}
		return mass(other) / (mass(shape) + mass(other));
	}

	public static boolean moves(CraftShape shape) {
		return shape.kind() == CraftKind.TRACK;
	}

	public static CraftMotion pushed(CraftMotion before, CraftMotion now, Vec3d push, double fastest) {
		if (push.length() == 0) {
			return now;
		}
		Vec3d way = now.position().add(push).subtract(before.position());
		double part = way.horizontalLength() > fastest ? fastest / way.horizontalLength() : 1;
		Vec3d place = new Vec3d(before.position().x() + way.x() * part, now.position().y(),
			before.position().z() + way.z() * part);
		boolean isStopped = Heading.forward(now.yaw(), 0).scale(now.speed()).dot(push) < 0;
		return new CraftMotion(place, now.yaw(), now.pitch(), now.roll(), isStopped ? now.speed() * SPEED_LEFT : now.speed());
	}

	static double mass(CraftShape shape) {
		return shape.length() * HullBoxes.width(shape) * shape.height() * (1 + shape.weight().ordinal() / 2.0);
	}

	private static Vec3d side(Vec3d ahead) {
		return new Vec3d(-ahead.z(), 0, ahead.x());
	}

	private static double reach(CraftShape shape, Vec3d ahead, Vec3d axis) {
		return shape.length() / 2.0 * Math.abs(ahead.dot(axis))
			+ HullBoxes.width(shape) / 2 * Math.abs(side(ahead).dot(axis));
	}

	private static boolean isAtTheSameHeight(CraftShape shape, CraftMotion now, CraftShape other, CraftMotion otherNow) {
		return now.position().y() < otherNow.position().y() + HullBoxes.top(other)
			&& otherNow.position().y() < now.position().y() + HullBoxes.top(shape);
	}
}
