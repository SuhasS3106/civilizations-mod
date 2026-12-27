package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.function.IntFunction;

public record MissileFlight(Vec3d place, Vec3d speed, double fastest, double left, Vec3d seen, boolean decoyed,
		boolean lost) {
	public static final double SPEED = 4;
	public static final double PILOTED_SPEED = 6;
	public static final double MAXIMUM_TURN = 0.08;
	public static final double HIT_DISTANCE = 2.5;
	public static final double DECOY_DISTANCE = 40;
	private static final double LAUNCH_SPEED = 2;
	private static final int TICKS_OF_ACCELERATION = 20;
	private static final double ACCELERATION = (PILOTED_SPEED - LAUNCH_SPEED) / TICKS_OF_ACCELERATION;
	private static final double LOST_CLIMB = 0.1;

	public static MissileFlight launch(Vec3d from, Vec3d to, double range, boolean decoyed) {
		return new MissileFlight(from, to.subtract(from).normalize().scale(SPEED), SPEED, range, to, decoyed, false);
	}

	public static MissileFlight launchByAPlayer(Vec3d from, Vec3d to, double range, boolean decoyed, Vec3d carried) {
		Vec3d way = to.subtract(from).normalize();
		double added = Math.max(0, carried.dot(way));
		return new MissileFlight(from, way.scale(LAUNCH_SPEED + added), PILOTED_SPEED + added, range, to, decoyed, false);
	}

	public MissileFlight pointed(Vec3d way) {
		return new MissileFlight(place, way.normalize().scale(speed.length()), fastest, left, seen, decoyed, lost);
	}

	public MissileFlight from(Vec3d actualPlace) {
		return new MissileFlight(actualPlace, speed, fastest, left, seen, decoyed, lost);
	}

	public MissileFlight next(Optional<Vec3d> target) {
		double pace = Math.min(fastest, speed.length() + ACCELERATION);
		Vec3d faster = speed.normalize().scale(pace);
		boolean isLost = lost || target.filter(this::isFollowed).isEmpty();
		Vec3d steered = isLost ? awayFromTheGround(faster)
			: Guidance.turn(place, faster, meeting(target.orElseThrow(), pace), MAXIMUM_TURN * pace / SPEED);
		return new MissileFlight(place.add(steered), steered, fastest, left - pace, target.orElse(seen), decoyed, isLost);
	}

	private boolean isFollowed(Vec3d target) {
		return !decoyed || target.subtract(place).length() > DECOY_DISTANCE;
	}

	private Vec3d meeting(Vec3d target, double pace) {
		double ticks = target.subtract(place).length() / pace;
		return target.add(target.subtract(seen).scale(ticks));
	}

	private static Vec3d awayFromTheGround(Vec3d speed) {
		return new Vec3d(speed.x(), Math.max(speed.y(), LOST_CLIMB * SPEED), speed.z());
	}

	public boolean hits(Vec3d target) {
		if (lost) {
			return false;
		}
		Vec3d before = place.subtract(speed);
		double along = Math.clamp(target.subtract(before).dot(speed) / speed.dot(speed), 0, 1);
		return before.add(speed.scale(along)).subtract(target).length() <= HIT_DISTANCE;
	}

	public boolean isOver() {
		return left <= 0;
	}

	public boolean reaches(IntFunction<Vec3d> path) {
		MissileFlight flight = this;
		for (int tick = 1; !flight.isOver(); tick++) {
			Vec3d target = path.apply(tick);
			flight = flight.next(Optional.of(target));
			if (flight.hits(target)) {
				return true;
			}
		}
		return false;
	}

	public static IntFunction<Vec3d> straightOn(Craft craft) {
		CraftMotion motion = craft.motion;
		return tick -> motion.position().add(motion.velocity().scale(tick));
	}
}
