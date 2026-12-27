package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Flight;
import io.github.suhass3106.civilizations.sim.military.craft.PilotMovement.Levers;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class EmptyFlight {
	private static final double GRAVITY = 0.04;
	private static final double AIR = 0.985;
	private static final double TIP_PER_TICK = 0.25;
	private static final double SPIN_PER_TICK = 0.2;
	private static final double FASTEST_SPIN = 14;
	private static final double FALLING_PITCH = 20;
	private static final double FALLING_ROLL = 12;
	private static final double LEAN_PER_TICK = 0.5;
	private static final double SETTLE_PER_TICK = 3;
	private static final double HILL = 1;
	private static final double LEVEL = 1.0E-3;
	private static final double CHUNK = 16;

	public record Step(CraftMotion motion, double impact) {
	}

	private Vec3d velocity;
	private double spin;

	public EmptyFlight(Vec3d velocity) {
		this.velocity = velocity;
	}

	public Step step(CraftMotion now, CraftShape shape, MotionGround ground) {
		if (!isReady(now.position(), ground) || isParked(now, ground)) {
			return new Step(now, 0);
		}
		return shape.kind() == CraftKind.WING ? glide(now, shape, ground) : fall(now, ground);
	}

	private Step glide(CraftMotion now, CraftShape shape, MotionGround ground) {
		boolean grounded = PilotMovement.isOnGround(now.position(), ground);
		Attitude attitude = Attitude.of(now);
		Vec3d path = velocity.length() > 0 ? velocity.normalize() : attitude.nose();
		Attitude next = grounded ? settled(now) : attitude.tipDown(TIP_PER_TICK);
		Flight after = PilotMovement.step(new Flight(now.position(), attitude, path, now.speed()), next,
			new Levers(0, false, grounded), PilotLimits.of(shape, 1, false), ground);
		Vec3d before = velocity;
		velocity = after.path().scale(after.speed());
		boolean hitsAWall = !grounded && now.speed() > 0 && after.speed() == 0;
		if (hitsAWall) {
			return new Step(after.motion(), now.speed());
		}
		boolean lands = !grounded && PilotMovement.isOnGround(after.position(), ground);
		double drop = Math.max(-before.y(), now.position().y() - after.position().y());
		return new Step(after.motion(), lands ? Math.max(0, drop) : 0);
	}

	private Step fall(CraftMotion now, MotionGround ground) {
		if (PilotMovement.isOnGround(now.position(), ground)) {
			velocity = Vec3d.ZERO;
			spin = 0;
			return new Step(new Flight(now.position(), settled(now), Vec3d.ZERO, 0).motion(), 0);
		}
		velocity = velocity.subtract(new Vec3d(0, GRAVITY, 0)).scale(AIR);
		spin = Math.min(FASTEST_SPIN, spin + SPIN_PER_TICK);
		Vec3d next = now.position().add(velocity);
		if (!isReady(next, ground)) {
			return new Step(now, 0);
		}
		double floor = ground.height(next.x(), next.z());
		boolean hitsAWall = floor - now.position().y() > HILL;
		Vec3d place = hitsAWall ? now.position() : new Vec3d(next.x(), Math.max(floor, next.y()), next.z());
		CraftMotion after = new CraftMotion(place, Heading.wrap(now.yaw() + spin),
			Heading.approach(now.pitch(), FALLING_PITCH, LEAN_PER_TICK),
			Heading.approach(now.roll(), FALLING_ROLL, LEAN_PER_TICK), 0);
		double impact = hitsAWall ? velocity.length() : next.y() <= floor ? -velocity.y() : 0;
		return new Step(after, Math.max(0, impact));
	}

	private static Attitude settled(CraftMotion now) {
		return Attitude.of(now.yaw(), Heading.approach(now.pitch(), 0, SETTLE_PER_TICK),
			Heading.approach(now.roll(), 0, SETTLE_PER_TICK));
	}

	private static boolean isParked(CraftMotion now, MotionGround ground) {
		return now.speed() == 0 && Math.abs(now.pitch()) + Math.abs(now.roll()) < LEVEL
			&& PilotMovement.isOnGround(now.position(), ground);
	}

	private static boolean isReady(Vec3d at, MotionGround ground) {
		return ground.ready((int) Math.floor(at.x() / CHUNK), (int) Math.floor(at.z() / CHUNK));
	}
}
