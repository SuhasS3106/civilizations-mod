package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntConsumer;

public final class TownWork {
	public static final long BASE_WOOD = 8;
	public static final int CAMP_PERCENT = 50;
	public static final long WOOL_PER_DAY = 2;
	public static final int CLOTH_LIMIT_PERCENT = 5;
	private static final int GATHERING_LIMIT_DIVISOR = 2;

	private TownWork() {
	}

	public static void daily(Village town) {
		output(town, town.workedBuildings::add).forEach(town.stockpile::add);
	}

	public static Map<String, Long> output(Village town) {
		return output(town, building -> { });
	}

	private static Map<String, Long> output(Village town, IntConsumer worked) {
		Map<String, Long> made = new TreeMap<>();
		long hands = town.citizens.stream().filter(c -> c.livingAdult() && c.job == Job.IDLE).count();
		for (Building building : town.buildings.stream().sorted(Comparator.comparingInt(Building::id)).toList()) {
			Effects effects = town.buildingEffects.get(building.id());
			if (effects == null || effects.produces() == null) {
				continue;
			}
			long slots = Math.max(1, effects.jobSlots());
			long workers = Math.min(hands, slots);
			hands -= workers;
			long amount = effects.producesPerDay() * workers * CAMP_PERCENT / (slots * 100);
			if (amount > 0) {
				made.merge(effects.produces(), amount, Long::sum);
				worked.accept(building.id());
			}
		}
		if (!made.containsKey(Goods.WOOL)) {
			long wool = town.buildings.stream()
				.filter(b -> Building.STABLE.equals(b.definitionId()) || Building.LARGE_FIELD.equals(b.definitionId()))
				.count() * WOOL_PER_DAY;
			wool = Math.min(wool, roomForCloth(town.stockpile, Goods.WOOL));
			if (wool > 0) {
				made.merge(Goods.WOOL, wool, Long::sum);
			}
		}
		long gathered = gathered(town, hands);
		if (gathered > 0) {
			made.merge(Goods.WOOD, gathered, Long::sum);
		}
		return made;
	}

	static long roomForCloth(Stockpile stockpile, String good) {
		return Math.max(0, stockpile.capacity() * CLOTH_LIMIT_PERCENT / 100 - stockpile.count(good));
	}

	private static long gathered(Village town, long hands) {
		if (town.citizens.stream().noneMatch(Citizen::livingAdult)) {
			return 0;
		}
		long limit = town.stockpile.capacity() / GATHERING_LIMIT_DIVISOR;
		return Math.clamp(limit - town.stockpile.count(Goods.WOOD), 0, BASE_WOOD + hands);
	}
}
