package io.github.suhass3106.civilizations.sim.military.craft;

public record ExhaustFlame(double length, double brightness, double boost) {
	public static final ExhaustFlame NONE = new ExhaustFlame(0, 0, 0);
	public static final ExhaustFlame ROCKET = new ExhaustFlame(12, 1, 0);
	public static final int MOST_RINGS = 5;
	private static final double IDLE_LENGTH = 1.5;
	private static final double FULL_LENGTH = 5;
	private static final double BOOST_LENGTH = 9;
	private static final double FASTEST_BOOST_LENGTH = 14;
	private static final double IDLE_BRIGHTNESS = 0.5;
	private static final double FULL_BRIGHTNESS = 0.85;
	private static final double SMALLEST = 0.05;

	public static ExhaustFlame of(boolean runs, double throttle, double speedShare, boolean boosts) {
		if (!runs) {
			return NONE;
		}
		double speed = Math.clamp(speedShare, 0, 1);
		if (boosts) {
			return new ExhaustFlame(BOOST_LENGTH + (FASTEST_BOOST_LENGTH - BOOST_LENGTH) * speed, 1, 1);
		}
		double power = (Math.clamp(throttle, 0, 1) + speed) / 2;
		return new ExhaustFlame(IDLE_LENGTH + (FULL_LENGTH - IDLE_LENGTH) * power,
			IDLE_BRIGHTNESS + (FULL_BRIGHTNESS - IDLE_BRIGHTNESS) * power, 0);
	}

	public boolean isVisible() {
		return brightness > SMALLEST && length > SMALLEST;
	}

	public boolean boosts() {
		return boost > 1.0 / 2;
	}

	public int rings() {
		return (int) Math.round(boost * MOST_RINGS);
	}

	public ExhaustFlame towards(ExhaustFlame next, double part) {
		return new ExhaustFlame(length + (next.length - length) * part, brightness + (next.brightness - brightness) * part,
			boost + (next.boost - boost) * part);
	}
}
