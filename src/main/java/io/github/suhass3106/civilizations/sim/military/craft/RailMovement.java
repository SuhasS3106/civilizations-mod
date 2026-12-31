package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CraftSections;
import java.util.Optional;

public final class RailMovement implements Movement {
	public static final double REACH = 3;
	private static final double ON_THE_RAIL = 0.3;
	private static final double WHEELS_FROM_THE_MIDDLE = 1.0 / 3;
	private static final double ARRIVED = 3;
	private static final double SLOW_DOWN = 12;

	private final double halfWheelbase;

	public RailMovement(double length) {
		halfWheelbase = length * WHEELS_FROM_THE_MIDDLE;
	}

	@Override
	public CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		Optional<RailTrack.Spot> rail = ground.rails().nearest(now.position(), REACH);
		if (rail.isEmpty()) {
			return new CraftMotion(now.position(), now.yaw(), now.pitch(), 0, 0);
		}
		if (rail.get().distance() > ON_THE_RAIL) {
			Vec3d way = rail.get().place().subtract(now.position());
			Vec3d nearer = now.position().add(way.scale(Math.min(1, profile.maxSpeed() / way.length())));
			return new CraftMotion(nearer, now.yaw(), now.pitch(), 0, 0);
		}
		double speed = Heading.nextSpeedOnLand(now.speed(), control.power() * profile.maxSpeed(), profile,
			control.brake());
		Vec3d forward = Heading.forward(now.yaw(), now.pitch());
		RailTrack rails = ground.rails();
		boolean isBlocked = speed != 0
			&& rails.walk(rail.get().place(), forward.scale(Math.signum(speed)), halfWheelbase, control.turn()).isAtTheEnd();
		double way = isBlocked ? 0 : speed;
		Vec3d place = way == 0 ? now.position()
			: rails.walk(rail.get().place(), forward.scale(Math.signum(way)), Math.abs(way), control.turn()).place();
		return onTheWheels(rails, place, now, control.turn(), profile.turnDegrees(), way);
	}

	public Optional<CraftMotion> settle(CraftMotion wanted, RailTrack rails, double reach) {
		return rails.nearest(wanted.position(), reach).map(rail -> onTheWheels(rails, rail.place(),
			CraftMotion.at(rail.place(), along(rail.way(), Heading.forward(wanted.yaw(), 0))), 0, 180, 0));
	}

	public static CraftSections.Place place(CraftMotion now, CraftShape shape) {
		return new CraftSections.Place(now.position(), Heading.forward(now.yaw(), now.pitch()), shape.length(),
			now.speed(), shape.profile().wayToStop(now.speed()));
	}

	public static CraftControl steer(CraftMotion now, Vec3d wanted, MovementProfile profile) {
		double ahead = wanted.subtract(now.position()).dot(Heading.forward(now.yaw(), 0));
		boolean mustBrake = Math.abs(ahead) <= Math.max(ARRIVED, profile.wayToStop(now.speed()));
		return mustBrake ? new CraftControl(0, 0, now.yaw(), 0, true)
			: new CraftControl(ahead / SLOW_DOWN, 0, now.yaw(), 0, false);
	}

	private CraftMotion onTheWheels(RailTrack rails, Vec3d place, CraftMotion now, double turn, double mostDegrees,
			double speed) {
		Vec3d forward = Heading.forward(now.yaw(), now.pitch());
		Vec3d wheelbase = rails.walk(place, forward, halfWheelbase, turn).place()
			.subtract(rails.walk(place, forward.scale(-1), halfWheelbase, 0).place());
		if (wheelbase.length() < 1) {
			return new CraftMotion(place, now.yaw(), now.pitch(), 0, speed);
		}
		double yaw = Heading.wrap(now.yaw() + Math.clamp(Heading.wrap(yaw(wheelbase) - now.yaw()), -mostDegrees,
			mostDegrees));
		double pitch = -Math.toDegrees(Math.atan2(wheelbase.y(), wheelbase.horizontalLength()));
		return new CraftMotion(place, yaw, pitch, 0, speed);
	}

	private static double along(Vec3d way, Vec3d forward) {
		return yaw(way.dot(forward) < 0 ? way.scale(-1) : way);
	}

	private static double yaw(Vec3d way) {
		return Math.toDegrees(Math.atan2(-way.x(), way.z()));
	}
}
