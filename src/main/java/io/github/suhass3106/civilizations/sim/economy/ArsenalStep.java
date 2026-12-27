package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Works;
import java.util.Comparator;
import java.util.List;

public final class ArsenalStep {
	public static final long METAL_RESERVE = 20;
	public static final int DAYS_IN_STORE = 10;

	record Product(String good, long amount, long powder, long metal) {
		static final Product CARTRIDGES = new Product(Goods.LIGHT_AMMUNITION, 8, 1, 1);
		static final Product SHELLS = new Product(Goods.HEAVY_AMMUNITION, 1, 2, 2);
	}

	private ArsenalStep() {
	}

	public static void run(Village village) {
		long cartridges = village.buildingEffects.values().stream().mapToLong(e -> e.works().cartridgesPerDay()).sum();
		long shells = village.buildingEffects.values().stream().mapToLong(e -> e.works().shellsPerDay()).sum();
		List<Building> byId = village.buildings.stream().sorted(Comparator.comparingInt(Building::id)).toList();
		for (Building building : byId) {
			if (!village.buildingEffects.containsKey(building.id())) {
				continue;
			}
			Works works = village.buildingEffects.get(building.id()).works();
			double staff = Staffing.ratio(village, building.id()) * village.factoryShare;
			boolean madeShells = make(village, Product.SHELLS, Math.round(works.shellsPerDay() * staff),
				shells * DAYS_IN_STORE);
			boolean madeCartridges = make(village, Product.CARTRIDGES, Math.round(works.cartridgesPerDay() * staff),
				cartridges * DAYS_IN_STORE);
			if (madeShells || madeCartridges) {
				village.workedBuildings.add(building.id());
			}
		}
	}

	private static boolean make(Village village, Product product, long rate, long most) {
		long powder = village.stockpile.count(Goods.POWDER) / product.powder();
		long metal = Math.max(0, village.stockpile.count(Goods.METAL) - METAL_RESERVE) / product.metal();
		long missing = Math.max(0, most - village.stockpile.count(product.good()));
		long room = village.stockpile.capacity() - village.stockpile.total();
		long wanted = Math.min(rate, missing) / product.amount();
		long times = Math.min(wanted, Math.min(powder, metal));
		if (times <= 0 || times * (product.amount() - product.powder() - product.metal()) > room) {
			return false;
		}
		village.stockpile.remove(Goods.POWDER, times * product.powder());
		village.stockpile.remove(Goods.METAL, times * product.metal());
		village.stockpile.add(product.good(), times * product.amount());
		return true;
	}
}
