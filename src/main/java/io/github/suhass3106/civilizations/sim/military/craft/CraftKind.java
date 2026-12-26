package io.github.suhass3106.civilizations.sim.military.craft;

public enum CraftKind {
	TRACK,
	WING,
	HOVER,
	HULL;

	public static CraftKind of(String movement) {
		return switch (movement) {
			case "wing" -> WING;
			case "hover" -> HOVER;
			case "hull" -> HULL;
			default -> TRACK;
		};
	}

	public boolean flies() {
		return this == WING || this == HOVER;
	}
}
