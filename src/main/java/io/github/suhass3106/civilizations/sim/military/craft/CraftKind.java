package io.github.suhass3106.civilizations.sim.military.craft;

public enum CraftKind {
	TRACK,
	WING,
	HOVER,
	TETHER,
	HULL,
	RAIL;

	public static CraftKind of(String movement) {
		return switch (movement) {
			case "wing" -> WING;
			case "hover" -> HOVER;
			case "tether" -> TETHER;
			case "hull" -> HULL;
			case "rail" -> RAIL;
			default -> TRACK;
		};
	}

	public boolean flies() {
		return this == WING || this == HOVER || this == TETHER;
	}

	public boolean hasAPilot() {
		return this == WING || this == HOVER;
	}

	public boolean isOnLand() {
		return this == TRACK || this == RAIL;
	}
}
