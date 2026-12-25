package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.function.Predicate;

public final class CraftStones {
	public static final String LIGHT_ROUNDS = "light_ammunition";

	private CraftStones() {
	}

	public static void refill(MilitaryCatalog catalog, Craft craft, UnitType type) {
		if (hasAWeapon(catalog, type, weapon -> weapon.heavy() && weapon.ammunition().equals(WeaponType.NO_AMMUNITION))) {
			craft.heavyAmmunition = Math.max(craft.heavyAmmunition, (int) type.supply().ammunitionPerDay());
		}
	}

	public static void load(MilitaryCatalog catalog, Craft craft, Stockpile stock) {
		catalog.unit(craft.typeId).ifPresent(type -> {
			if (hasAWeapon(catalog, type, weapon -> weapon.ammunition().equals(Goods.HEAVY_AMMUNITION))) {
				int missing = Math.max(0, (int) type.supply().ammunitionPerDay() - craft.heavyAmmunition);
				craft.heavyAmmunition += (int) stock.remove(Goods.HEAVY_AMMUNITION, missing);
			}
			int light = type.ai().parameters().getOrDefault(LIGHT_ROUNDS, 0.0).intValue();
			craft.lightAmmunition += (int) stock.remove(Goods.LIGHT_AMMUNITION, Math.max(0, light - craft.lightAmmunition));
		});
	}

	private static boolean hasAWeapon(MilitaryCatalog catalog, UnitType type, Predicate<WeaponType> test) {
		return type.weapons().stream().flatMap(id -> catalog.weapon(id).stream()).anyMatch(test);
	}
}
