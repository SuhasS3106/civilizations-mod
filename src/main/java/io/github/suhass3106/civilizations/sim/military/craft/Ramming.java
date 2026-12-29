package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Ramming {
	private static final double SOFT = 0.2;
	private static final double DEADLY = 1.2;
	private static final double TOUCHES = 0.1;
	private static final double DECK_MARGIN = 1;

	public record Mover(CraftShape shape, CraftMotion motion, Vec3d velocity) {
		private double middle() {
			return motion.position().y() + HullBoxes.top(shape) / 2;
		}
	}

	private Ramming() {
	}

	public static boolean touches(Mover one, Mover other) {
		if (standsOnTheDeck(one, other) || standsOnTheDeck(other, one) || heightOverlap(one, other) <= 0) {
			return false;
		}
		for (Vec3d axis : HullPush.axes(one.motion(), other.motion())) {
			if (sideOverlap(one, other, axis) <= 0) {
				return false;
			}
		}
		return true;
	}

	public static double hitSpeed(Mover one, Mover other) {
		Vec3d way = one.motion().position().subtract(other.motion().position());
		Vec3d approach = one.velocity().subtract(other.velocity());
		double heightSpeed = closing(approach.y(), one.middle() - other.middle());
		double speed = heightSpeed;
		double shortest = ticksSinceContact(heightOverlap(one, other), heightSpeed);
		for (Vec3d axis : HullPush.axes(one.motion(), other.motion())) {
			double axisSpeed = closing(approach.dot(axis), way.dot(axis));
			double ticks = ticksSinceContact(sideOverlap(one, other, axis), axisSpeed);
			if (ticks < shortest) {
				shortest = ticks;
				speed = axisSpeed;
			}
		}
		return speed;
	}

	public static double lostShare(CraftShape struck, CraftShape other, double speed) {
		if (speed < SOFT) {
			return 0;
		}
		double force = speed / DEADLY * HullPush.mass(other) / HullPush.mass(struck);
		return Math.min(1, force * force);
	}

	public static boolean standsOnTheDeck(Mover aircraft, Mover ship) {
		return aircraft.shape().kind().flies() && ship.shape().deck()
			.filter(deck -> aircraft.motion().position().y() >= ship.motion().position().y() + deck.height() - DECK_MARGIN)
			.isPresent();
	}

	private static double closing(double approach, double way) {
		return Math.max(0, way < 0 ? approach : -approach);
	}

	private static double ticksSinceContact(double overlap, double speed) {
		return speed > 0 ? overlap / speed : Double.MAX_VALUE;
	}

	private static double heightOverlap(Mover one, Mover other) {
		return (HullBoxes.top(one.shape()) + HullBoxes.top(other.shape())) / 2 - Math.abs(one.middle() - other.middle());
	}

	private static double sideOverlap(Mover one, Mover other, Vec3d axis) {
		return HullPush.overlap(one.shape(), one.motion(), other.shape(), other.motion(), axis) + TOUCHES;
	}
}
