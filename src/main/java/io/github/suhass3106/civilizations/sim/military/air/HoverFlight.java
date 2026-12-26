package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

final class HoverFlight {
	static final double CRUISE_HEIGHT = 16;
	static final double STAND_OFF = 70;
	private static final double OVER_THE_PLACE = 4;
	private static final double OFF_THE_GROUND = 6;
	private static final double SLOW_FROM = 40;
	private static final double SLOWEST = 0.05;
	private static final double LOOK_AHEAD = 48;
	private static final double SAMPLE = 4;
	private static final double STEEP = 60;
	private static final double DEGREES_FOR_A_BLOCK = 8;
	private static final double SINK = 15;
	static final double FALL = 90;

	private HoverFlight() {
	}

	static Manoeuvre next(Mission mission, CraftMotion motion, Strip pad, MotionGround ground) {
		Vec3d at = motion.position();
		double height = at.y() - ground.height(at.x(), at.z());
		double distance = flat(at, mission.target());
		double near = mission.kind().fights() ? STAND_OFF : OVER_THE_PLACE;
		Manoeuvre now = mission.manoeuvre();
		return switch (now) {
			case TAKE_OFF -> height > OFF_THE_GROUND ? Manoeuvre.CLIMB : now;
			case CLIMB -> height >= CRUISE_HEIGHT * 0.8 ? Manoeuvre.CRUISE : now;
			case CRUISE -> distance <= near ? Manoeuvre.ATTACK_RUN : now;
			case ATTACK_RUN -> distance > 2 * near ? Manoeuvre.CRUISE : now;
			case TURN_AWAY -> Manoeuvre.CRUISE;
			case RETURN -> flat(at, pad.start()) <= OVER_THE_PLACE ? Manoeuvre.APPROACH : now;
			case APPROACH -> Manoeuvre.LAND;
			case WAIT, LAND -> now;
		};
	}

	static CraftControl steer(Mission mission, CraftMotion motion, Strip pad, MotionGround ground) {
		Vec3d at = motion.position();
		return switch (mission.manoeuvre()) {
			case WAIT -> new CraftControl(0, 0, motion.yaw(), 0, true);
			case TAKE_OFF, CLIMB -> new CraftControl(0, 0, motion.yaw(), -STEEP, false);
			case CRUISE, TURN_AWAY -> go(motion, mission.target(), ground);
			case ATTACK_RUN -> mission.kind().comesDown() ? sink(at, mission.target())
				: stay(motion, mission.target(), ground);
			case RETURN -> go(motion, pad.start(), ground);
			case APPROACH, LAND -> sink(at, pad.start());
		};
	}

	static CraftControl fall(CraftMotion motion) {
		return new CraftControl(0, 0, motion.yaw(), FALL, true);
	}

	private static CraftControl stay(CraftMotion motion, Vec3d target, MotionGround ground) {
		double yaw = flat(motion.position(), target) < 1 ? motion.yaw() : yaw(motion.position(), target);
		return new CraftControl(0, 0, yaw, pitch(motion, 0, ground), true);
	}

	private static CraftControl go(CraftMotion motion, Vec3d target, MotionGround ground) {
		Vec3d at = motion.position();
		double power = Math.clamp(flat(at, target) / SLOW_FROM, SLOWEST, 1.0);
		return new CraftControl(power, 0, yaw(at, target), pitch(motion, LOOK_AHEAD, ground), false);
	}

	private static CraftControl sink(Vec3d at, Vec3d place) {
		double way = flat(at, place);
		return new CraftControl(way < 0.5 ? 0 : Math.min(SLOWEST, way / SLOW_FROM), 0, yaw(at, place), SINK, way < 0.5);
	}

	private static double pitch(CraftMotion motion, double look, MotionGround ground) {
		double wanted = highestAhead(motion, look, ground) + CRUISE_HEIGHT;
		return Math.clamp((motion.position().y() - wanted) * DEGREES_FOR_A_BLOCK, -FALL, STEEP);
	}

	private static double highestAhead(CraftMotion motion, double look, MotionGround ground) {
		Vec3d at = motion.position();
		double x = -Math.sin(Math.toRadians(motion.yaw()));
		double z = Math.cos(Math.toRadians(motion.yaw()));
		double highest = ground.height(at.x(), at.z());
		for (double along = SAMPLE; along <= look; along += SAMPLE) {
			highest = Math.max(highest, ground.height(at.x() + x * along, at.z() + z * along));
		}
		return highest;
	}

	private static double yaw(Vec3d from, Vec3d to) {
		return Math.toDegrees(Math.atan2(from.x() - to.x(), to.z() - from.z()));
	}

	private static double flat(Vec3d a, Vec3d b) {
		return Math.hypot(a.x() - b.x(), a.z() - b.z());
	}
}
