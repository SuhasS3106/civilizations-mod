package io.github.suhass3106.civilizations.sim.military.craft;

public final class CraftMoves {
	private static final double SPIN_PER_TICK = 0.9;
	private static final double POWER_CHANGE = 0.02;
	private static final double TURN_CHANGE = 0.2;
	private static final double GEAR_CHANGE = 0.04;
	private static final double RAMP_CHANGE = 0.02;
	private static final double AIM_CHANGE = 8;
	private static final double GEAR_ALTITUDE = 8;

	public record Step(double travelled, double turn, double altitude, double power, double lookYaw, double lookPitch,
			boolean atShore) {
	}

	public record View(float distance, float turn, float spin, float gear, float ramp, float aimYaw, float aimPitch) {
		public static final View STILL = new View(0, 0, 0, 0, 0, 0, 0);

		private View towards(View next, float part) {
			return new View(between(distance, next.distance, part), between(turn, next.turn, part),
				between(spin, next.spin, part), between(gear, next.gear, part), between(ramp, next.ramp, part),
				between(aimYaw, next.aimYaw, part), between(aimPitch, next.aimPitch, part));
		}

		private static float between(float from, float to, float part) {
			return from + (to - from) * part;
		}
	}

	private View before = View.STILL;
	private View now = View.STILL;
	private double power;

	public void tick(Step step) {
		power = Heading.approach(power, step.power(), POWER_CHANGE);
		before = now;
		now = new View((float) (now.distance() + step.travelled()),
			(float) Heading.approach(now.turn(), step.turn(), TURN_CHANGE),
			(float) (now.spin() + power * SPIN_PER_TICK),
			(float) Heading.approach(now.gear(), step.altitude() > GEAR_ALTITUDE ? 1 : 0, GEAR_CHANGE),
			(float) Heading.approach(now.ramp(), step.atShore() ? 1 : 0, RAMP_CHANGE),
			(float) aimed(now.aimYaw(), step.lookYaw()),
			(float) Heading.approach(now.aimPitch(), step.lookPitch(), AIM_CHANGE));
	}

	private static double aimed(double yaw, double target) {
		return yaw + Math.clamp(Heading.wrap(target - yaw), -AIM_CHANGE, AIM_CHANGE);
	}

	public View view(float partialTick) {
		return before.towards(now, partialTick);
	}
}
