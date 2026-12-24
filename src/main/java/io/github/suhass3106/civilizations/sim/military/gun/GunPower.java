package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.Locale;

public enum GunPower {
	FASTER_RELOAD,
	BOUNCES,
	MORE_BODIES,
	FIRE_SECONDS,
	SLOW_SECONDS,
	PUSH_BACK,
	FREE_SHOT,
	TELEPORT_COOLDOWN;

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}
}
