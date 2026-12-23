package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;

public final class RefineryStep {
	public record Batch(long ore, long energy, long wood) {
		public static final Batch NONE = new Batch(0, 0, 0);

		public long metal() {
			return ore;
		}
	}

	private RefineryStep() {
	}

	public static void run(Village village, long woodReserve) {
		Batch batch = plan(village, woodReserve);
		village.energy -= batch.energy();
		village.stockpile.remove(Goods.WOOD, batch.wood());
		village.stockpile.remove(Goods.ORE, batch.ore());
		village.stockpile.add(Goods.METAL, batch.metal());
	}

	public static Batch plan(Village village, long woodReserve) {
		if (village.stockpile.total() >= village.stockpile.capacity()) {
			return Batch.NONE;
		}
		long want = village.buildings.stream().mapToLong(building -> rate(village, building)).sum();
		long fromEnergy = Math.min(village.energy, want);
		long spareWood = Math.max(0, village.stockpile.count(Goods.WOOD) - woodReserve);
		long fromWood = Math.min(spareWood, want - fromEnergy);
		long refines = Math.min(village.stockpile.count(Goods.ORE), fromEnergy + fromWood);
		if (refines <= 0) {
			return Batch.NONE;
		}
		long energyUsed = Math.min(fromEnergy, refines);
		return new Batch(refines, energyUsed, refines - energyUsed);
	}

	private static long rate(Village village, Building building) {
		Effects effects = village.buildingEffects.get(building.id());
		return effects == null ? 0 : Math.round(effects.refinesPerDay() * Staffing.ratio(village, building.id()));
	}
}
