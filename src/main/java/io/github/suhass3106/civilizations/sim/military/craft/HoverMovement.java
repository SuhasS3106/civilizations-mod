package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.OptionalDouble;

public final class HoverMovement implements Movement {
	private static final double HIGHEST = 400;
	private static final double CLIMB_SHARE = 0.5;
	private static final double LEAN = 15;
	private static final double LEAN_PER_TICK = 1.5;
	private static final double ON_GROUND = 0.01;
	private static final double CHUNK = 16;
	private static final double SEARCH = 24;
	private static final double SEARCH_STEP = 2;
	private static final double ROUGH = 1;

	@Override
	public CraftMotion step(CraftMotion now, CraftControl control, MovementProfile profile, MotionGround ground) {
		Vec3d at = now.position();
		boolean grounded = at.y() - ground.height(at.x(), at.z()) <= ON_GROUND;
		double limit = profile.turnDegrees();
		double turn = Math.clamp(Heading.wrap(control.noseYaw() - now.yaw()) + control.turn() * limit, -limit, limit);
		double yaw = grounded ? now.yaw() : Heading.wrap(now.yaw() + turn);
		double wanted = grounded || !isReady(at, yaw, control.power(), ground) ? 0 : control.power() * profile.maxSpeed();
		double speed = grounded ? 0 : Heading.nextSpeed(now.speed(), wanted, profile, control.brake());
		double climb = -Math.sin(Math.toRadians(Math.clamp(control.nosePitch(), -90.0, 90.0)))
			* profile.maxSpeed() * CLIMB_SHARE;
		Vec3d next = at.add(Heading.forward(yaw, 0).scale(speed));
		double height = Math.min(HIGHEST, at.y() + climb);
		if (ground.height(next.x(), next.z()) > height) {
			boolean isAHill = ground.height(next.x(), next.z()) - at.y() > profile.maxSlope() + Math.max(0, climb)
				&& speed != 0;
			next = isAHill ? at : next;
			speed = isAHill ? 0 : speed;
			height = Math.max(height, ground.height(next.x(), next.z()));
		}
		double lean = Heading.approach(now.pitch(), LEAN * speed / profile.maxSpeed(), LEAN_PER_TICK);
		return new CraftMotion(new Vec3d(next.x(), height, next.z()), yaw, lean, 0, speed);
	}

	private static boolean isReady(Vec3d at, double yaw, double power, MotionGround ground) {
		Vec3d ahead = at.add(Heading.forward(yaw, 0).scale(2 * CHUNK * Math.signum(power)));
		return ground.ready((int) Math.floor(ahead.x() / CHUNK), (int) Math.floor(ahead.z() / CHUNK));
	}

	public static Optional<Vec3d> landing(AirDrop.Ground ground, Vec3d near, UnitType type) {
		int half = (int) Math.ceil(Math.max(type.body().width(), type.body().length()) / 2);
		Vec3d best = null;
		for (double x = -SEARCH; x <= SEARCH; x += SEARCH_STEP) {
			for (double z = -SEARCH; z <= SEARCH; z += SEARCH_STEP) {
				double away = Math.hypot(x, z);
				if (best != null && away >= best.subtract(near).horizontalLength()) {
					continue;
				}
				Vec3d middle = new Vec3d(near.x() + x, near.y(), near.z() + z);
				OptionalDouble height = flat(ground, middle, half);
				if (height.isPresent()) {
					best = new Vec3d(middle.x(), height.getAsDouble(), middle.z());
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static OptionalDouble flat(AirDrop.Ground ground, Vec3d middle, int half) {
		double lowest = Double.MAX_VALUE;
		double highest = -Double.MAX_VALUE;
		for (int x = -half; x <= half; x++) {
			for (int z = -half; z <= half; z++) {
				OptionalDouble height = ground.dry(middle.x() + x, middle.z() + z);
				if (height.isEmpty()) {
					return OptionalDouble.empty();
				}
				lowest = Math.min(lowest, height.getAsDouble());
				highest = Math.max(highest, height.getAsDouble());
				if (highest - lowest > ROUGH) {
					return OptionalDouble.empty();
				}
			}
		}
		return OptionalDouble.of(highest);
	}
}
