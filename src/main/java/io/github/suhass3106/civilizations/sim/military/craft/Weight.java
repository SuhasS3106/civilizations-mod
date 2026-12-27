package io.github.suhass3106.civilizations.sim.military.craft;

import java.util.Arrays;
import java.util.Locale;

public enum Weight {
	LIGHT(2, 1, 3),
	MEDIUM(3, 1.5, 4),
	HEAVY(4, 2, 5);

	private static final int TICKS_PER_SECOND = 20;
	private static final double TURN_SHARE = 0.25;

	private final double secondsToFullSpeed;
	private final double secondsToStop;
	private final double lean;

	Weight(double secondsToFullSpeed, double secondsToStop, double lean) {
		this.secondsToFullSpeed = secondsToFullSpeed;
		this.secondsToStop = secondsToStop;
		this.lean = lean;
	}

	public static Weight named(String id) {
		return Arrays.stream(values()).filter(weight -> weight.id().equals(id)).findFirst().orElse(null);
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public double acceleration(double fullSpeed) {
		return fullSpeed / (secondsToFullSpeed * TICKS_PER_SECOND);
	}

	public double braking(double fullSpeed) {
		return fullSpeed / (secondsToStop * TICKS_PER_SECOND);
	}

	public int ticksToFullTurn() {
		return (int) Math.round(secondsToFullSpeed * TURN_SHARE * TICKS_PER_SECOND);
	}

	public double lean() {
		return lean;
	}
}
