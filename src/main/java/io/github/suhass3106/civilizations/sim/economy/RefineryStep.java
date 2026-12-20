package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;

public final class RefineryStep {
	private RefineryStep() {
	}

	public static void run(Village village, long woodReserve) {
		for (Building building : village.buildings) {
			Effects effects = village.buildingEffects.get(building.id());
			if (effects != null && effects.refinesPerDay() > 0) {
				refine(village, building, effects, woodReserve);
			}
		}
	}

	private static void refine(Village village, Building building, Effects effects, long woodReserve) {
		if (village.stockpile.total() >= village.stockpile.capacity()) {
			return;
		}
		long want = Math.round(effects.refinesPerDay() * Staffing.ratio(village, building.id()));
		long fromEnergy = Math.min(village.energy, want);
		long spareWood = Math.max(0, village.stockpile.count(Goods.WOOD) - woodReserve);
		long fromWood = Math.min(spareWood, want - fromEnergy);
		long refines = Math.min(village.stockpile.count(Goods.ORE), fromEnergy + fromWood);
		if (refines <= 0) {
			return;
		}
		long energyUsed = Math.min(fromEnergy, refines);
		village.energy -= energyUsed;
		village.stockpile.remove(Goods.WOOD, refines - energyUsed);
		village.stockpile.remove(Goods.ORE, refines);
		village.stockpile.add(Goods.METAL, refines);
	}
}
