package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.Time;

public record CraftCare(double condition, boolean inReserve, int reserveDays, long ticksToReady) {
	public static final CraftCare NEW = new CraftCare(1, false, 0, 0);
	public static final long WAKE_TICKS = Time.DAY;

	public boolean isReady() {
		return !inReserve && ticksToReady <= 0;
	}

	public CraftCare reserve() {
		return new CraftCare(condition, true, 0, 0);
	}

	public CraftCare wake() {
		return new CraftCare(condition, false, 0, WAKE_TICKS);
	}

	public CraftCare after(long ticks) {
		return ticksToReady <= 0 ? this : new CraftCare(condition, inReserve, reserveDays, Math.max(0, ticksToReady - ticks));
	}

	public CraftCare nextReserveDay(int cycle) {
		return new CraftCare(condition, inReserve, (reserveDays + 1) % cycle, ticksToReady);
	}

	public CraftCare better(double part) {
		return new CraftCare(Math.clamp(condition + part, 0, 1), inReserve, reserveDays, ticksToReady);
	}
}
