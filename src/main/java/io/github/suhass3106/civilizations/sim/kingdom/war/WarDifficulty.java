package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import java.util.Locale;

public enum WarDifficulty {
	EASY(0.15, 20, 2, 200L, 2400L, 0),
	NORMAL(0.0, 10, 1, 100L, 1200L, 10),
	HARD(-0.05, 10, 1, 60L, 600L, 20);

	public static final String KEY = "war_difficulty";
	public static final double MAX_CHANCE = 0.95;

	private final double addedChance;
	private final int quietDays;
	private final int choice;
	private final long nearTicks;
	private final long farTicks;
	private final int fear;

	WarDifficulty(double addedChance, int quietDays, int choice, long nearTicks, long farTicks, int fear) {
		this.addedChance = addedChance;
		this.quietDays = quietDays;
		this.choice = choice;
		this.nearTicks = nearTicks;
		this.farTicks = farTicks;
		this.fear = fear;
	}

	public static WarDifficulty of(CivWorldState state) {
		String saved = state.military.switches.get(KEY);
		if (saved == null) {
			return NORMAL;
		}
		for (WarDifficulty value : values()) {
			if (value.id().equalsIgnoreCase(saved)) {
				return value;
			}
		}
		return NORMAL;
	}

	public void set(CivWorldState state) {
		state.military.switches.put(KEY, id());
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public double addedChance() {
		return addedChance;
	}

	public int quietDays() {
		return quietDays;
	}

	public int choice() {
		return choice;
	}

	public long nearTicks() {
		return nearTicks;
	}

	public long farTicks() {
		return farTicks;
	}

	public int fear() {
		return fear;
	}
}
