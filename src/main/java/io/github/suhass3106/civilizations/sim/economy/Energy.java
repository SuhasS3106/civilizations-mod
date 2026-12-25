package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Village;

public final class Energy {
	public static final long LIMIT = 6600;

	private Energy() {
	}

	public static void store(Village village, EnergySources sources, String item) {
		village.energy = Math.min(LIMIT, village.energy + sources.units(item));
	}

	static void burn(Village village, EnergySources sources, long needed) {
		for (EnergySource source : sources.fuels()) {
			long missing = Math.max(0, needed - village.energy);
			long burnt = Math.min(EnergySources.free(village, source.item()), Math.ceilDiv(missing, source.units()));
			village.stockpile.remove(source.item(), burnt);
			village.energy += burnt * source.units();
		}
	}
}
