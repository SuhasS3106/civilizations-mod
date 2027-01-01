package io.github.suhass3106.civilizations.sim.kingdom;

public record ComplexSettings(
	int radius,
	int enlargedRadius,
	long enlargeCoins,
	long enlargeSteel,
	int enlargeBuildings,
	int demandDays,
	int movesPerDay,
	int foodDays,
	int maxHeightDifference
) {
	public static ComplexSettings defaults() {
		return new ComplexSettings(112, 144, 1500, 100, 3, 3, 4, 5, 10);
	}
}
