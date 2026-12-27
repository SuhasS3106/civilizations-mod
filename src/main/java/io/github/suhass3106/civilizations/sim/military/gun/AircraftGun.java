package io.github.suhass3106.civilizations.sim.military.gun;

import io.github.suhass3106.civilizations.sim.military.gun.GunStats.Handling;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.List;

public final class AircraftGun {
	private static final double SPEED = 8;
	private static final double SPREAD = 0.4;

	private AircraftGun() {
	}

	public static GunStats stats(WeaponType weapon) {
		return new GunStats(weapon.id(), weapon.damage(), 1, 1, 1, weapon.interval(),
			weapon.reach() / Ballistics.LAST_RANGE, SPEED, 0, SPREAD, SPREAD, 0, 0, weapon.ammunition(), List.of(),
			Handling.USUAL);
	}
}
