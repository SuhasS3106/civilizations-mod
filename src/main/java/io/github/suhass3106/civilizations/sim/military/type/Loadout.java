package io.github.suhass3106.civilizations.sim.military.type;

import java.util.List;
import java.util.Optional;

public record Loadout(Optional<WeaponType> shot, Optional<WeaponType> close, Optional<WeaponType> thrown,
		int ammunitionPerShot) {
	public static final Loadout NOTHING = new Loadout(Optional.empty(), Optional.empty(), Optional.empty(), 0);
	private static final double BOW_RANGE = 16;

	public static Loadout of(MilitaryCatalog catalog, String unitId) {
		List<WeaponType> weapons = catalog.unit(unitId).map(UnitType::weapons).orElse(List.of()).stream()
			.flatMap(id -> catalog.weapon(id).stream()).toList();
		Optional<WeaponType> shot = weapons.stream().filter(weapon -> weapon.weaponClass() == WeaponClass.BOW
			|| weapon.weaponClass() == WeaponClass.FIREARM || weapon.weaponClass() == WeaponClass.MACHINE_GUN).findFirst();
		return new Loadout(shot, first(weapons, WeaponClass.CLOSE_COMBAT), first(weapons, WeaponClass.BOMB),
			shot.map(WeaponType::ammunitionPerShot).orElse(0));
	}

	private static Optional<WeaponType> first(List<WeaponType> weapons, WeaponClass wanted) {
		return weapons.stream().filter(weapon -> weapon.weaponClass() == wanted).findFirst();
	}

	public Loadout free() {
		return new Loadout(shot, close, thrown, 0);
	}

	public Optional<WeaponType> gun() {
		return shot.filter(weapon -> weapon.gun().isPresent());
	}

	public Optional<WeaponType> bayonet() {
		return shot.isPresent() ? close : Optional.empty();
	}

	public double range() {
		return gun().map(WeaponType::reach).orElse(BOW_RANGE);
	}
}
