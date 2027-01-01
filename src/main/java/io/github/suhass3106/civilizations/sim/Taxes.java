package io.github.suhass3106.civilizations.sim;

public final class Taxes {
	private Taxes() {
	}

	public static final double MAX_TAX_RATE = 2.0;

	public static double rate(Village village) {
		return Double.isNaN(village.taxRate) ? 0 : Math.clamp(village.taxRate, 0, MAX_TAX_RATE);
	}

	public static long daily(Village village, SimConfig config) {
		if (!village.kind.has(VillageKind.Trait.PAYS_TAXES)) {
			return 0;
		}
		double total = 0;
		for (Citizen c : village.citizens) {
			if (!c.livingAdult()) {
				continue;
			}
			double multiplier = c.employed() ? config.employedMultiplier() : 1;
			total += config.taxBase() * rate(village) * multiplier * propertyValue(village, c);
		}
		return (long) Math.floor(total);
	}

	public static double propertyValue(Village village, Citizen citizen) {
		return 1.0;
	}
}
