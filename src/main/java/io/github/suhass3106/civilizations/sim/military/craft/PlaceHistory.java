package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class PlaceHistory {
	public static final int LONGEST = 10;
	private static final int DRAWN_BEHIND = 3;
	private static final int SPEED_TICKS = 5;
	private static final int MILLIS_IN_A_TICK = 50;

	private final Vec3d[] places = new Vec3d[LONGEST + 1];
	private int added;

	public static int ticksBehind(int pingMillis) {
		return Math.min(LONGEST, DRAWN_BEHIND + Math.max(0, pingMillis) / MILLIS_IN_A_TICK);
	}

	public void add(Vec3d place) {
		places[added % places.length] = place;
		added++;
	}

	public boolean isEmpty() {
		return added == 0;
	}

	public Vec3d velocityBeforeNow() {
		int ticks = Math.min(SPEED_TICKS, added - 2);
		return ticks <= 0 ? Vec3d.ZERO : before(1).subtract(before(1 + ticks)).scale(1.0 / ticks);
	}

	public Vec3d before(int ticks) {
		int oldest = Math.min(added, places.length) - 1;
		return places[(added - 1 - Math.clamp(ticks, 0, oldest)) % places.length];
	}
}
