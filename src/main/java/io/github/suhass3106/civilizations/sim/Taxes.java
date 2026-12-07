package io.github.suhass3106.civilizations.sim;

public final class Taxes {
	private Taxes() {
	}

	public static long daily(Village village, SimConfig config) {
		double total = 0;
		for (Citizen c : village.citizens) {
			if (!c.livingAdult()) {
				continue;
			}
			double multiplier = c.employed() ? config.employedMultiplier() : 1;
			total += config.taxBase() * village.taxRate * multiplier * propertyValue(village, c);
		}
		return (long) Math.floor(total);
	}

	public static double propertyValue(Village village, Citizen citizen) {
		return 1.0;
	}
}
