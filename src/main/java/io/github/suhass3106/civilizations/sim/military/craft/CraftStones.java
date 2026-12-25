package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;

public final class CraftStones {
	private CraftStones() {
	}

	public static void refill(MilitaryCatalog catalog, Craft craft, UnitType type) {
		boolean usesStones = type.weapons().stream().flatMap(id -> catalog.weapon(id).stream())
			.anyMatch(weapon -> weapon.heavy() && weapon.ammunition().equals(WeaponType.NO_AMMUNITION));
		if (usesStones) {
			craft.heavyAmmunition = Math.max(craft.heavyAmmunition, (int) type.supply().ammunitionPerDay());
		}
	}
}
