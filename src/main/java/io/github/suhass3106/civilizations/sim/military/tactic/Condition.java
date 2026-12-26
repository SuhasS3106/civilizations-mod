package io.github.suhass3106.civilizations.sim.military.tactic;

import java.util.Set;

public record Condition(String kind, double value) {
	public static final String NEVER = "never";
	public static final String ENEMY_NEAR = "enemy_near";
	public static final String ENEMY_FOLLOWS = "enemy_follows";
	public static final String ARRIVED = "arrived";
	public static final String FRIENDS_FIGHT = "friends_fight";
	public static final String MORALE_BELOW = "morale_below";
	public static final String TICKS = "ticks";
	public static final String CHANCE_BELOW = "chance_below";
	public static final String ENEMY_SUPPRESSED = "enemy_suppressed";
	public static final String ENEMY_ADVANCES = "enemy_advances";
	public static final String AIR_WON = "air_won";
	public static final String GUNS_EMPTY = "guns_empty";
	public static final Set<String> OF_A_PHASE = Set.of(NEVER, ENEMY_NEAR, ARRIVED, FRIENDS_FIGHT, MORALE_BELOW,
		TICKS, CHANCE_BELOW, ENEMY_SUPPRESSED, ENEMY_ADVANCES, AIR_WON, GUNS_EMPTY);
	public static final Condition FOREVER = new Condition(NEVER, 0);
}
