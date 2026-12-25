package io.github.suhass3106.civilizations.sim.military.tactic;

public record Condition(String kind, double value) {
	public static final String NEVER = "never";
	public static final String ENEMY_NEAR = "enemy_near";
	public static final String ENEMY_FOLLOWS = "enemy_follows";
	public static final String ARRIVED = "arrived";
	public static final String FRIENDS_FIGHT = "friends_fight";
	public static final String MORALE_BELOW = "morale_below";
	public static final String TICKS = "ticks";
	public static final Condition FOREVER = new Condition(NEVER, 0);
}
