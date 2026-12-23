package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;

public record ResourceTally(long coins, long food, long foodEatenPerDay, long wood, long ore, long metal, long stored,
		long capacity) {
	private static final int FULL_FOOD_DAYS = 10;
	private static final int NEARLY_FULL_PERCENT = 90;

	public static ResourceTally of(Village village, SimConfig config) {
		return new ResourceTally(village.treasury.balance(), village.food, DailyStep.foodConsumption(village, config),
			village.stockpile.count(Goods.WOOD), village.stockpile.count(Goods.ORE), village.stockpile.count(Goods.METAL),
			village.stockpile.total(), village.stockpile.capacity());
	}

	public int foodPercent() {
		return Meters.percent(food, foodEatenPerDay * FULL_FOOD_DAYS);
	}

	public int storagePercent(long amount) {
		return Meters.percent(amount, capacity);
	}

	public boolean storageNearlyFull() {
		return nearlyFull(stored, capacity);
	}

	public static boolean nearlyFull(long stored, long capacity) {
		return Meters.percent(stored, capacity) >= NEARLY_FULL_PERCENT;
	}
}
