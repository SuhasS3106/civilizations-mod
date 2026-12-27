package io.github.suhass3106.civilizations.sim.military.craft;

public enum Trigger {
	CLICK,
	HOLD,
	SECOND;

	public boolean firesTheGun(CraftKind kind, boolean hasAGun, boolean hasHeavyWeapons) {
		return hasAGun && switch (kind) {
			case WING, HOVER -> this == HOLD;
			case TRACK, RAIL -> this == SECOND || this == HOLD && !hasHeavyWeapons;
			default -> false;
		};
	}

	public boolean firesHeavyWeapons(CraftKind kind, boolean hasAGun) {
		return switch (this) {
			case CLICK -> !kind.hasAPilot() || !hasAGun;
			case HOLD -> false;
			case SECOND -> kind.hasAPilot();
		};
	}
}
