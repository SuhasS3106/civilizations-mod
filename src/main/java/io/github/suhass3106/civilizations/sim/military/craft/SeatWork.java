package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.List;

public final class SeatWork {
	private static final int LOADER_NUMERATOR = 3;
	private static final int LOADER_DENOMINATOR = 4;

	private SeatWork() {
	}

	public static List<String> weapons(UnitType type, String seat, boolean gunnerIsAPlayer) {
		List<String> weapons = type.weapons();
		if (weapons.isEmpty() || seat == null || seat.isEmpty()) {
			return List.of();
		}
		if (Crew.DRIVER.equals(seat)) {
			if (!gunnerIsAPlayer) {
				return List.copyOf(weapons);
			}
			if (weapons.size() <= 1) {
				return List.of();
			}
			return weapons.subList(1, weapons.size()).stream().filter(SeatWork::isMachineGun).toList();
		}
		if (!isGunner(seat)) {
			return List.of();
		}
		List<String> gunners = Crew.seats(type).stream().filter(SeatWork::isGunner).toList();
		int index = gunners.indexOf(seat);
		if (index < 0) {
			return List.of();
		}
		if (gunners.size() == 1) {
			if (weapons.size() > 1 && isMachineGun(weapons.get(1))) {
				return List.of(weapons.getFirst());
			}
			return List.copyOf(weapons);
		}
		if (weapons.size() == 1) {
			return List.of(weapons.getFirst());
		}
		if (index >= weapons.size()) {
			return List.of(weapons.getFirst());
		}
		if (index == gunners.size() - 1) {
			return List.copyOf(weapons.subList(index, weapons.size()));
		}
		return List.of(weapons.get(index));
	}

	public static int reload(int interval, boolean loaderIsThere, boolean playerInTheCrew) {
		if (interval <= 0) {
			return interval;
		}
		return loaderIsThere && playerInTheCrew ? Math.max(1, interval * LOADER_NUMERATOR / LOADER_DENOMINATOR) : interval;
	}

	public static boolean looksFar(String seat) {
		return seat != null && (seat.equals("sailor") || seat.startsWith("sailor_")
			|| seat.equals("spotter") || seat.equals("guard"));
	}

	public static boolean isGunner(String seat) {
		return seat != null && (seat.equals("gunner") || seat.startsWith("gunner_"));
	}

	private static boolean isMachineGun(String weaponId) {
		return weaponId.equals("machine_gun") || weaponId.endsWith(":machine_gun");
	}
}
