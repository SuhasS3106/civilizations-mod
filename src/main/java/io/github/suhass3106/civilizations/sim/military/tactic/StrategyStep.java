package io.github.suhass3106.civilizations.sim.military.tactic;

public record StrategyStep(String group, String action, Condition until) {
	public static final String HOLD = "hold";
	public static final String HIDE = "hide";
	public static final String ATTACK = "attack";
	public static final String CHARGE = "charge";
	public static final String GO_TO_THE_SIDE = "go_to_the_side";
	public static final String GO_BACK = "go_back";
	public static final String BOMBARD = "bombard";
	public static final String SUPPORT = "support";
	public static final String SCOUT = "scout";
	public static final String LAND = "land";
	public static final String CAMP = "camp";
}
