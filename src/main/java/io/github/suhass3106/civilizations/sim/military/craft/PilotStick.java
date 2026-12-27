package io.github.suhass3106.civilizations.sim.military.craft;

public final class PilotStick {
	private static final double SMOOTH_SECONDS = 0.06;
	private static final double RUDDER_SECONDS = 0.15;
	private static final double LONGEST_BACKLOG = 0.25;
	private static final double RUDDER_RATE = 25;
	private static final double BANK_RATE = 18;
	private static final double FALL_RATE = 60;
	private static final double TURN_AWAY_RATE = 90;
	private static final double STEER_RATE = 50;
	private static final double FULL_STEER_SPEED = 0.3;
	private static final double WHEEL_RATE = 120;
	private static final double SETTLE_RATE = 40;
	private static final double STEEPEST_ON_WHEELS = 15;

	public record Situation(double speed, boolean grounded, boolean turnsAway) {
	}

	private double pitch;
	private double roll;
	private double rudder;

	public void push(double pitchUp, double rollRight, PilotLimits limits) {
		pitch = limited(pitch + pitchUp, limits.pitchRate() * LONGEST_BACKLOG);
		roll = limited(roll + rollRight, limits.rollRate() * LONGEST_BACKLOG);
	}

	public Attitude turn(Attitude now, double pedal, double seconds, Situation situation, PilotLimits limits) {
		rudder += (pedal - rudder) * share(seconds, RUDDER_SECONDS);
		return situation.grounded() ? onWheels(now, seconds, situation.speed(), limits)
			: inTheAir(now, seconds, situation, limits);
	}

	private Attitude inTheAir(Attitude now, double seconds, Situation situation, PilotLimits limits) {
		double grip = limits.grip(situation.speed());
		double bank = -now.right().y() * BANK_RATE * seconds;
		Attitude steered = now.pitchUp(takePitch(seconds, limits.pitchRate() * grip))
			.rollRight(takeRoll(seconds, limits.rollRate() * grip))
			.yawRight(rudder * RUDDER_RATE * grip * seconds)
			.turnRight(bank + (situation.turnsAway() ? TURN_AWAY_RATE * seconds : 0));
		double missing = 1 - situation.speed() / limits.minSpeed();
		return missing > 0 ? steered.tipDown(missing * FALL_RATE * seconds) : steered;
	}

	private Attitude onWheels(Attitude now, double seconds, double speed, PilotLimits limits) {
		double climb = -now.pitch();
		double pull = takePitch(seconds, limits.pitchRate());
		if (climb < 0) {
			climb = Heading.approach(climb, 0, WHEEL_RATE * seconds);
		} else if (speed < limits.minSpeed()) {
			climb = Heading.approach(climb, 0, SETTLE_RATE * seconds);
		} else {
			climb = Math.clamp(climb + pull, 0, Math.max(climb, STEEPEST_ON_WHEELS));
		}
		roll = 0;
		double steer = rudder * STEER_RATE * Math.min(1, speed / FULL_STEER_SPEED) * seconds;
		return Attitude.of(now.yaw() + steer, -climb, Heading.approach(now.roll(), 0, WHEEL_RATE * seconds));
	}

	private double takePitch(double seconds, double rate) {
		double taken = limited(pitch * share(seconds, SMOOTH_SECONDS), rate * seconds);
		pitch -= taken;
		return taken;
	}

	private double takeRoll(double seconds, double rate) {
		double taken = limited(roll * share(seconds, SMOOTH_SECONDS), rate * seconds);
		roll -= taken;
		return taken;
	}

	private static double share(double seconds, double smooth) {
		return 1 - Math.exp(-seconds / smooth);
	}

	private static double limited(double value, double most) {
		return Math.clamp(value, -most, most);
	}
}
