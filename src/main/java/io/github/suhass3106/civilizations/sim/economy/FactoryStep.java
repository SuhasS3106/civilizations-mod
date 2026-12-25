package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.List;

public final class FactoryStep {
	public static final int POWDER_FROM_ONE_ORE = 2;

	public record Batch(long ore, long energy, long wood, long metal, long powder) {
		public static final Batch NONE = new Batch(0, 0, 0, 0, 0);

		private Batch and(Batch other) {
			return new Batch(ore + other.ore, energy + other.energy, wood + other.wood, metal + other.metal,
				powder + other.powder);
		}
	}

	private FactoryStep() {
	}

	public static void run(Village village, long woodReserve) {
		Batch batch = plan(village, woodReserve);
		village.energy -= batch.energy();
		village.stockpile.remove(Goods.WOOD, batch.wood());
		village.stockpile.remove(Goods.ORE, batch.ore());
		village.stockpile.add(Goods.METAL, batch.metal());
		village.stockpile.add(Goods.POWDER, batch.powder());
	}

	public static Batch plan(Village village, long woodReserve) {
		if (village.stockpile.total() >= village.stockpile.capacity()) {
			return Batch.NONE;
		}
		long ore = village.stockpile.count(Goods.ORE);
		long wood = Math.max(0, village.stockpile.count(Goods.WOOD) - woodReserve);
		Batch used = Batch.NONE;
		List<Building> byId = village.buildings.stream().sorted(Comparator.comparingInt(Building::id)).toList();
		for (Building building : byId) {
			Effects effects = village.buildingEffects.get(building.id());
			if (effects == null) {
				continue;
			}
			double staff = Staffing.ratio(village, building.id()) * village.factoryShare;
			used = used.and(refine(Math.round(effects.refinesPerDay() * staff), ore - used.ore(), wood - used.wood(),
				village.energy - used.energy()));
			used = used.and(makePowder(Math.round(effects.powderPerDay() * staff), ore - used.ore(), wood - used.wood()));
		}
		return used;
	}

	private static Batch refine(long rate, long ore, long wood, long energy) {
		long fromEnergy = Math.min(energy, rate);
		long refines = Math.min(ore, fromEnergy + Math.min(wood, rate - fromEnergy));
		if (refines <= 0) {
			return Batch.NONE;
		}
		long energyUsed = Math.min(fromEnergy, refines);
		return new Batch(refines, energyUsed, refines - energyUsed, refines, 0);
	}

	private static Batch makePowder(long rate, long ore, long wood) {
		long times = Math.min(rate / POWDER_FROM_ONE_ORE, Math.min(ore, wood));
		return times <= 0 ? Batch.NONE : new Batch(times, 0, times, 0, times * POWDER_FROM_ONE_ORE);
	}
}
