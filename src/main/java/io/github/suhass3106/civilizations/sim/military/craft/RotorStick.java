package io.github.suhass3106.civilizations.sim.military.craft;

public final class RotorStick {
	public static final double STEEPEST = 35;
	static final double MOST_ROLL = 40;
	private static final double CRUISE_TILT = 25;
	private static final double MOUSE_RATE = 90;
	private static final double LONGEST_BACKLOG = 0.25;
	private static final double SMOOTH_SECONDS = 0.06;
	private static final double PEDAL_SECONDS = 0.15;
	private static final double PEDAL_RATE = 70;
	private static final double BANK_RATE = 60;
	private static final double KEY_RATE = 50;
	private static final double SECONDS_BEFORE_IT_LEVELS = 0.4;
	private static final double LEVEL_RATE = 25;
	private static final double SKID_RATE = 60;

	private double pitch;
	private double roll;
	private double pedals;
	private double idleSeconds;

	public void push(double pitchUp, double rollRight) {
		pitch = PilotStick.limited(pitch - pitchUp, MOUSE_RATE * LONGEST_BACKLOG);
		roll = PilotStick.limited(roll + rollRight, MOUSE_RATE * LONGEST_BACKLOG);
		if (pitchUp != 0 || rollRight != 0) {
			idleSeconds = 0;
		}
	}

	public Attitude turn(Attitude now, double pedal, double ahead, double seconds, boolean grounded, double speedShare) {
		pedals += (pedal - pedals) * PilotStick.share(seconds, PEDAL_SECONDS);
		idleSeconds += seconds;
		if (grounded) {
			pitch = 0;
			roll = 0;
			return Attitude.of(now.yaw(), Heading.approach(now.pitch(), 0, SKID_RATE * seconds),
				Heading.approach(now.roll(), 0, SKID_RATE * seconds));
		}
		double lower = taken(pitch, seconds);
		double right = taken(roll, seconds);
		pitch -= lower;
		roll -= right;
		double tilt = ahead != 0 ? Heading.approach(now.pitch(), ahead * CRUISE_TILT, KEY_RATE * seconds)
			: levelled(now.pitch(), seconds);
		double bank = PilotStick.limited(levelled(now.roll(), seconds) + right, MOST_ROLL);
		double turn = pedals * PEDAL_RATE + Math.sin(Math.toRadians(bank)) * BANK_RATE * speedShare;
		return Attitude.of(Heading.wrap(now.yaw() + turn * seconds), PilotStick.limited(tilt + lower, STEEPEST), bank);
	}

	private double levelled(double angle, double seconds) {
		return idleSeconds < SECONDS_BEFORE_IT_LEVELS ? angle : Heading.approach(angle, 0, LEVEL_RATE * seconds);
	}

	private static double taken(double backlog, double seconds) {
		return PilotStick.limited(backlog * PilotStick.share(seconds, SMOOTH_SECONDS), MOUSE_RATE * seconds);
	}
}
