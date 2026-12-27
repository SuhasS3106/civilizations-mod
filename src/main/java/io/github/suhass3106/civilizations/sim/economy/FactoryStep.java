package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class FactoryStep {
	public static final int POWDER_FROM_ONE_ORE = 2;
	public static final int WOOL_PER_FABRIC = 2;

	public record Batch(long ore, long energy, long wood, long metal, long powder) {
		public static final Batch NONE = new Batch(0, 0, 0, 0, 0);

		private boolean madeGoods() {
			return metal > 0 || powder > 0;
		}

		private Batch and(Batch other) {
			return new Batch(ore + other.ore, energy + other.energy, wood + other.wood, metal + other.metal,
				powder + other.powder);
		}
	}

	private FactoryStep() {
	}

	public static void run(Village village, long woodReserve) {
		run(village, woodReserve, EnergySources.WOOD_ONLY);
	}

	public static void run(Village village, long woodReserve, EnergySources sources) {
		Map<Integer, Batch> batches = batches(village, woodReserve, sources);
		batches.forEach((building, batch) -> {
			if (batch.madeGoods()) {
				village.workedBuildings.add(building);
			}
		});
		Batch batch = batches.values().stream().reduce(Batch.NONE, Batch::and);
		Energy.burn(village, sources, batch.energy());
		village.energy -= batch.energy();
		village.stockpile.remove(Goods.WOOD, batch.wood());
		village.stockpile.remove(Goods.ORE, batch.ore());
		village.stockpile.add(Goods.METAL, batch.metal());
		village.stockpile.add(Goods.POWDER, batch.powder());
		refineFabric(village);
	}

	private static void refineFabric(Village village) {
		long wool = village.stockpile.count(Goods.WOOL);
		if (wool < WOOL_PER_FABRIC) {
			return;
		}
		long capacity = 0;
		for (Building building : village.buildings) {
			Effects effects = village.buildingEffects.get(building.id());
			if (effects != null && effects.refinesPerDay() > 0) {
				double staff = Staffing.ratio(village, building.id()) * village.factoryShare;
				capacity += Math.round(effects.refinesPerDay() * staff);
			}
		}
		long room = TownWork.roomForCloth(village.stockpile, Goods.FABRIC);
		long made = Math.min(room, Math.min(capacity, wool / WOOL_PER_FABRIC));
		if (made > 0) {
			village.buildings.stream().filter(building -> refinesNow(village, building))
				.forEach(building -> village.workedBuildings.add(building.id()));
			village.stockpile.remove(Goods.WOOL, made * WOOL_PER_FABRIC);
			village.stockpile.add(Goods.FABRIC, made);
		}
	}

	public static Batch plan(Village village, long woodReserve) {
		return plan(village, woodReserve, EnergySources.WOOD_ONLY);
	}

	private static boolean refinesNow(Village village, Building building) {
		Effects effects = village.buildingEffects.get(building.id());
		return effects != null && effects.refinesPerDay() > 0 && Staffing.ratio(village, building.id()) > 0;
	}

	public static Batch plan(Village village, long woodReserve, EnergySources sources) {
		return batches(village, woodReserve, sources).values().stream().reduce(Batch.NONE, Batch::and);
	}

	private static Map<Integer, Batch> batches(Village village, long woodReserve, EnergySources sources) {
		Map<Integer, Batch> batches = new TreeMap<>();
		if (village.stockpile.total() >= village.stockpile.capacity()) {
			return batches;
		}
		long ore = village.stockpile.count(Goods.ORE);
		long wood = Math.max(0, village.stockpile.count(Goods.WOOD) - woodReserve);
		long energy = village.energy + sources.inStock(village);
		long woodUnits = sources.units(Goods.WOOD);
		Batch used = Batch.NONE;
		List<Building> byId = village.buildings.stream().sorted(Comparator.comparingInt(Building::id)).toList();
		for (Building building : byId) {
			Effects effects = village.buildingEffects.get(building.id());
			if (effects == null) {
				continue;
			}
			double staff = Staffing.ratio(village, building.id()) * village.factoryShare;
			Batch refined = refine(Math.round(effects.refinesPerDay() * staff), ore - used.ore(), wood - used.wood(),
				energy - used.energy(), woodUnits);
			used = used.and(refined);
			Batch powder = makePowder(Math.round(effects.powderPerDay() * staff), ore - used.ore(), wood - used.wood());
			used = used.and(powder);
			batches.put(building.id(), refined.and(powder));
		}
		return batches;
	}

	private static Batch refine(long rate, long ore, long wood, long energy, long woodUnits) {
		long fromEnergy = Math.min(energy, rate);
		long refines = Math.min(ore, fromEnergy + Math.min(wood * woodUnits, rate - fromEnergy));
		if (refines <= 0) {
			return Batch.NONE;
		}
		long energyUsed = Math.min(fromEnergy, refines);
		long woodUsed = Math.ceilDiv(refines - energyUsed, Math.max(1, woodUnits));
		return new Batch(refines, energyUsed, woodUsed, refines, 0);
	}

	private static Batch makePowder(long rate, long ore, long wood) {
		long times = Math.min(rate / POWDER_FROM_ONE_ORE, Math.min(ore, wood));
		return times <= 0 ? Batch.NONE : new Batch(times, 0, times, 0, times * POWDER_FROM_ONE_ORE);
	}
}
