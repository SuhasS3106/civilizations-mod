package io.github.suhass3106.civilizations.sim.military.type;

public record EraType(String id, int order, String theme, String commandTool, int commandRange) {
	public static final String START = "medieval";
	public static final EraType UNKNOWN = new EraType("", 0, "", "", 0);

	public boolean reaches(EraType other) {
		return order >= other.order;
	}
}
