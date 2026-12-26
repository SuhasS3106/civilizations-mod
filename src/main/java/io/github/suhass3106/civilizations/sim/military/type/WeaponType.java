package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.util.List;
import java.util.Optional;

public record WeaponType(String id, WeaponClass weaponClass, double damage, int interval, double reach,
		List<Double> hitDistances, Optional<GunStats> gun, Optional<Blast> blast, String ammunition,
		int ammunitionPerShot, Aim aim, Optional<Zones> zones) {
	public static final String NO_AMMUNITION = "";

	public WeaponType {
		hitDistances = List.copyOf(hitDistances);
	}

	public int meanInterval() {
		return gun.map(g -> interval + Math.ceilDiv(g.reloadTicks(), g.shots())).orElse(interval);
	}

	public boolean heavy() {
		return blast.isPresent();
	}

	public boolean guided() {
		return weaponClass == WeaponClass.GUIDED;
	}
}
