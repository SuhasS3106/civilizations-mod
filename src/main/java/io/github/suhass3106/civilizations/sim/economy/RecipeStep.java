package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RecipeStep {
	private static final double ROUNDING = 1e-6;

	public record Made(int buildingId, Recipe recipe, long times) {
		public long used(String good) {
			return times * recipe.uses().getOrDefault(good, 0L);
		}

		public long made(String good) {
			return recipe.makes().equals(good) ? times * recipe.amount() : 0;
		}
	}

	private static final class Store {
		private final Map<String, Long> goods;
		private long room;
		private long stored;
		private long fuel;

		private Store(Village village, EnergySources sources) {
			goods = new HashMap<>(village.stockpile.counts());
			room = village.stockpile.capacity() - village.stockpile.total();
			stored = village.energy;
			fuel = sources.inStock(village);
		}

		private long times(Recipe recipe, long most) {
			long times = most;
			for (Map.Entry<String, Long> use : recipe.uses().entrySet()) {
				times = Math.min(times, goods.getOrDefault(use.getKey(), 0L) / use.getValue());
			}
			if (recipe.energy() > 0) {
				times = Math.min(times, (stored + fuel) / recipe.energy());
			}
			if (recipe.makesEnergy()) {
				times = Math.min(times, (Energy.LIMIT - stored) / recipe.amount());
			}
			if (recipe.goodsAdded() > 0) {
				times = Math.min(times, room / recipe.goodsAdded());
			}
			return Math.max(0, times);
		}

		private void take(Recipe recipe, long times) {
			recipe.uses().forEach((good, amount) -> goods.merge(good, -amount * times, Long::sum));
			room -= recipe.goodsAdded() * times;
			long needed = recipe.energy() * times;
			long fromStore = Math.min(stored, needed);
			stored -= fromStore;
			fuel -= needed - fromStore;
			if (recipe.makesEnergy()) {
				stored +=recipe.amount() * times;
			} else {
				goods.merge(recipe.makes(), recipe.amount() * times, Long::sum);
			}
		}
	}

	private RecipeStep() {
	}

	public static List<Made> plan(Village village, EnergySources sources) {
		List<Made> all = new ArrayList<>();
		Store store = new Store(village, sources);
		for (Building building : factories(village)) {
			double work = work(village, building);
			for (Recipe recipe : recipes(village, building)) {
				long times = store.times(recipe, (long) Math.floor(work * recipe.timesPerDay() + ROUNDING));
				if (times > 0) {
					store.take(recipe, times);
					work -= (double) times / recipe.timesPerDay();
					all.add(new Made(building.id(), recipe, times));
				}
			}
		}
		return all;
	}

	public static void run(Village village, EnergySources sources) {
		for (Made made : plan(village, sources)) {
			village.workedBuildings.add(made.buildingId());
			Recipe recipe = made.recipe();
			long needed = recipe.energy() * made.times();
			Energy.burn(village, sources, needed);
			village.energy -= needed;
			recipe.uses().keySet().forEach(good -> village.stockpile.remove(good, made.used(good)));
			if (recipe.makesEnergy()) {
				village.energy = Math.min(Energy.LIMIT, village.energy + recipe.amount() * made.times());
			} else {
				village.stockpile.add(recipe.makes(), recipe.amount() * made.times());
			}
		}
	}

	static long kept(Village village, String good) {
		return factories(village).stream()
			.mapToLong(building -> recipes(village, building).stream()
				.mapToLong(recipe -> recipe.uses().getOrDefault(good, 0L)
					* Math.round(work(village, building) * recipe.timesPerDay())).max().orElse(0))
			.sum();
	}

	private static List<Building> factories(Village village) {
		return village.buildings.stream().filter(building -> !recipes(village, building).isEmpty())
			.sorted(Comparator.comparingInt(Building::id)).toList();
	}

	private static List<Recipe> recipes(Village village, Building building) {
		Effects effects = village.buildingEffects.get(building.id());
		return effects == null ? List.of() : effects.recipes();
	}

	private static double work(Village village, Building building) {
		return Staffing.ratio(village, building.id()) * village.factoryShare;
	}
}
