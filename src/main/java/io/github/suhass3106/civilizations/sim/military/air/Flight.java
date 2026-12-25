package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Flight {
	public static final double CRUISE_HEIGHT = 60;
	static final double LOWEST_HEIGHT = 20;
	private static final double OFF_THE_GROUND = 10;
	static final double ATTACK_FROM = 160;
	private static final double ATTACK_TO = 45;
	private static final double AWAY = 220;
	private static final double LINE_UP = 420;
	private static final double NEAR_THE_LINE = 60;
	private static final double FINAL = 200;
	private static final double LAST_CHANCE = 110;
	private static final double ON_THE_LINE = 3;
	private static final double GLIDE = Math.tan(Math.toRadians(9));
	private static final double LOOK_AHEAD = 60;
	private static final double LANDING_LOOK = 30;
	private static final double SAMPLE = 16;
	private static final double SAFE_SPEED = 1.1;
	private static final double CLIMB_ANGLE = 25;
	private static final double DIVE_ANGLE = 40;
	private static final double SINK_ANGLE = 4;
	private static final double ON_GROUND = 0.01;

	private Flight() {
	}

	public static Manoeuvre next(Manoeuvre now, CraftMotion motion, Vec3d target, Strip strip, MotionGround ground) {
		Vec3d at = motion.position();
		double height = height(at, ground);
		double distance = flat(at, target);
		return switch (now) {
			case TAKE_OFF -> height > OFF_THE_GROUND ? Manoeuvre.CLIMB : now;
			case CLIMB -> height >= CRUISE_HEIGHT * 0.9 ? Manoeuvre.CRUISE : now;
			case CRUISE -> distance < ATTACK_FROM ? Manoeuvre.ATTACK_RUN : now;
			case ATTACK_RUN -> distance < ATTACK_TO || height < LOWEST_HEIGHT ? Manoeuvre.TURN_AWAY : now;
			case TURN_AWAY -> distance > AWAY ? Manoeuvre.CRUISE : now;
			case RETURN -> flat(at, strip.point(-LINE_UP, 0)) < NEAR_THE_LINE ? Manoeuvre.APPROACH : now;
			case APPROACH -> approach(at, strip);
			case WAIT, LAND -> now;
		};
	}

	public static boolean hasLanded(Manoeuvre now, CraftMotion motion, MotionGround ground) {
		return now == Manoeuvre.LAND && motion.speed() == 0 && height(motion.position(), ground) <= ON_GROUND;
	}

	public static CraftControl steer(Manoeuvre now, CraftMotion motion, Vec3d target, Strip strip,
			MovementProfile profile, MotionGround ground) {
		Vec3d at = motion.position();
		double slow = profile.minSpeed() * SAFE_SPEED / profile.maxSpeed();
		return switch (now) {
			case WAIT -> new CraftControl(0, 0, motion.yaw(), 0, true);
			case TAKE_OFF -> new CraftControl(1, 0, strip.yaw(),
				motion.speed() < profile.minSpeed() * SAFE_SPEED ? 0 : -CLIMB_ANGLE, false);
			case CLIMB -> new CraftControl(1, 0, motion.yaw(), -CLIMB_ANGLE, false);
			case CRUISE -> cruise(motion, target, 1, ground);
			case ATTACK_RUN -> new CraftControl(1, 0, yaw(at, target), pitch(at, target), false);
			case TURN_AWAY -> cruise(motion, at.add(at.subtract(target)), 1, ground);
			case RETURN -> cruise(motion, strip.point(-LINE_UP, 0), 1, ground);
			case APPROACH -> glide(at, strip, slow, LOOK_AHEAD);
			case LAND -> height(at, ground) <= ON_GROUND
				? new CraftControl(0, 0, strip.yaw(), 0, true)
				: touchDown(glide(at, strip, slow, LANDING_LOOK));
		};
	}

	private static CraftControl touchDown(CraftControl glide) {
		return new CraftControl(glide.power(), 0, glide.noseYaw(), Math.max(SINK_ANGLE, glide.nosePitch()), false);
	}

	public static double fuelToGetHome(Vec3d at, Strip strip, double fuelPerBlock) {
		return (flat(at, strip.point(-LINE_UP, 0)) + LINE_UP + strip.length()) * fuelPerBlock;
	}

	static Vec3d lineUp(Strip strip) {
		return strip.point(-LINE_UP, 0);
	}

	static CraftMotion onTheGlide(CraftMotion motion, Strip strip) {
		Vec3d at = motion.position();
		double height = strip.start().y() + Math.max(0, -strip.along(at) * GLIDE);
		return new CraftMotion(new Vec3d(at.x(), height, at.z()), motion.yaw(), 0, 0, motion.speed());
	}

	private static Manoeuvre approach(Vec3d at, Strip strip) {
		double left = -strip.along(at);
		if (left > FINAL) {
			return Manoeuvre.APPROACH;
		}
		if (strip.aside(at) <= ON_THE_LINE) {
			return Manoeuvre.LAND;
		}
		return left < LAST_CHANCE ? Manoeuvre.RETURN : Manoeuvre.APPROACH;
	}

	private static CraftControl glide(Vec3d at, Strip strip, double power, double look) {
		double along = strip.along(at) + look;
		Vec3d aim = strip.point(along, Math.max(0, -along * GLIDE));
		return new CraftControl(power, 0, yaw(at, aim), pitch(at, aim), false);
	}

	private static CraftControl cruise(CraftMotion motion, Vec3d target, double power, MotionGround ground) {
		Vec3d at = motion.position();
		double yaw = yaw(at, target);
		double wanted = highestAhead(at, motion.yaw(), ground) + CRUISE_HEIGHT;
		double angle = Math.toDegrees(Math.atan2(at.y() - wanted, LOOK_AHEAD));
		return new CraftControl(power, 0, yaw, Math.clamp(angle, -DIVE_ANGLE, CLIMB_ANGLE), false);
	}

	private static double highestAhead(Vec3d at, double yaw, MotionGround ground) {
		double x = -Math.sin(Math.toRadians(yaw));
		double z = Math.cos(Math.toRadians(yaw));
		double highest = ground.height(at.x(), at.z());
		for (double along = SAMPLE; along <= ATTACK_FROM; along += SAMPLE) {
			highest = Math.max(highest, ground.height(at.x() + x * along, at.z() + z * along));
		}
		return highest;
	}

	private static double height(Vec3d at, MotionGround ground) {
		return at.y() - ground.height(at.x(), at.z());
	}

	private static double yaw(Vec3d from, Vec3d to) {
		return Math.toDegrees(Math.atan2(from.x() - to.x(), to.z() - from.z()));
	}

	private static double pitch(Vec3d from, Vec3d to) {
		return Math.clamp(Math.toDegrees(Math.atan2(from.y() - to.y(), flat(from, to))), -DIVE_ANGLE, DIVE_ANGLE);
	}

	private static double flat(Vec3d a, Vec3d b) {
		return Math.hypot(a.x() - b.x(), a.z() - b.z());
	}
}
