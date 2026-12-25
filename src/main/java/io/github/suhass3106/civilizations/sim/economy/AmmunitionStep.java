package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;

public final class AmmunitionStep {
	public static final int FROM_ONE_WOOD = 8;
	public static final int DAYS_IN_STORE = 10;

	private AmmunitionStep() {
	}

	public static void daily(Village village, long woodReserve) {
		long rate = village.buildingEffects.values().stream().mapToLong(Effects::lightAmmunitionPerDay).sum();
		long missing = Math.max(0, rate * DAYS_IN_STORE - village.stockpile.count(Goods.LIGHT_AMMUNITION));
		long room = Math.min(missing, village.stockpile.capacity() - village.stockpile.total());
		long wood = Math.max(0, village.stockpile.count(Goods.WOOD) - woodReserve);
		long used = Math.min(wood, Math.min(rate, room) / FROM_ONE_WOOD);
		if (used > 0) {
			village.stockpile.remove(Goods.WOOD, used);
			village.stockpile.add(Goods.LIGHT_AMMUNITION, used * FROM_ONE_WOOD);
		}
	}
}
