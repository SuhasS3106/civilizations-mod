package io.github.suhass3106.civilizations.sim.show;

import io.github.suhass3106.civilizations.sim.Time;

public final class WorkHours {
	public static final long START = 2000;
	public static final long NIGHT = 12000;
	private static final int LONGEST_DELAY = 400;
	private static final int DELAY_STEP = 97;
	private static final long MORNING_FIRE = 23000;
	private static final long EVENING_FIRE = 11000;
	private static final long BEDTIME = 14000;

	private WorkHours() {
	}

	public static boolean staffWorks(long dayTime, int buildingId) {
		long time = Math.floorMod(dayTime, Time.DAY);
		return time >= START + delay(buildingId) && time < NIGHT;
	}

	public static int delay(int buildingId) {
		return Math.floorMod(buildingId * DELAY_STEP, LONGEST_DELAY + 1);
	}

	public static boolean isDay(long dayTime) {
		return Math.floorMod(dayTime, Time.DAY) < NIGHT;
	}

	public static boolean isAtHome(long dayTime) {
		long time = Math.floorMod(dayTime, Time.DAY);
		return time >= MORNING_FIRE || time < START || time >= EVENING_FIRE && time < BEDTIME;
	}
}
