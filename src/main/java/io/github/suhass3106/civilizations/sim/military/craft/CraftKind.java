package io.github.suhass3106.civilizations.sim.military.craft;

public enum CraftKind {
	TRACK,
	WING,
	HULL;

	public static CraftKind of(String movement) {
		return switch (movement) {
			case "wing" -> WING;
			case "hull" -> HULL;
			default -> TRACK;
		};
	}
}
