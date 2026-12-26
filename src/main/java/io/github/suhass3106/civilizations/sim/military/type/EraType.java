package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.Garrison;

public record EraType(String id, int order, String theme, String commandTool, int commandRange,
		Garrison.Units garrison, double messengerSpeed, String clothes) {
	public static final double AT_ONCE = 0;
	public static final String START = "medieval";
	public static final Garrison.Units NO_GARRISON = new Garrison.Units("", "");
	public static final EraType UNKNOWN = new EraType("", 0, "", "", 0, NO_GARRISON);

	public EraType(String id, int order, String theme, String commandTool, int commandRange, Garrison.Units garrison) {
		this(id, order, theme, commandTool, commandRange, garrison, AT_ONCE, "");
	}

	public boolean reaches(EraType other) {
		return order >= other.order;
	}
}
