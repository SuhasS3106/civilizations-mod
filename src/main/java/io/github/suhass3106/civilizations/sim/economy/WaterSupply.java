package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class WaterSupply {
	public static final long WATER_PER_PERSON = 1;
	public static final long WATER_PER_INDUSTRIAL = 4;
	public static final long WELL_OUTPUT = 20;
	public static final long TRAIN_BATCH = 40;
	private static final Set<String> SOURCES = Set.of(Building.TOWN_HALL, "civilizations:dock");

	private WaterSupply() {
	}

	public static long demand(Village village) {
		long people = village.citizens.stream().filter(c -> !c.dead).count();
		long industry = village.buildings.stream()
			.filter(b -> village.buildingEffects.containsKey(b.id())
				&& (village.buildingEffects.get(b.id()).refinesPerDay() > 0
					|| village.buildingEffects.get(b.id()).healsPerDay() > 0))
			.count();
		return people * WATER_PER_PERSON + industry * WATER_PER_INDUSTRIAL;
	}

	public static long localSupply(Village village) {
		long sources = village.buildings.stream()
			.filter(b -> SOURCES.contains(b.definitionId()))
			.count();
		return Math.max(WELL_OUTPUT, sources * WELL_OUTPUT);
	}

	public static List<CarKind> waterTrainCars() {
		return List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.WAGON);
	}

	public static void daily(CivWorldState state) {
		for (Village village : state.villages) {
			long needed = demand(village);
			long space = needed + TRAIN_BATCH - village.stockpile.count(Goods.WATER);
			village.stockpile.add(Goods.WATER, Math.min(localSupply(village), space));
			if (village.stockpile.count(Goods.WATER) < needed) {
				deliverByRail(state, village, needed - village.stockpile.count(Goods.WATER));
			}
			village.stockpile.remove(Goods.WATER, Math.min(needed, village.stockpile.count(Goods.WATER)));
		}
	}

	public static long deliverByRail(CivWorldState state, Village needy, long needed) {
		long delivered = 0;
		for (Link link : state.links) {
			if (link.state != LinkState.WORKING || link.kind != LinkKind.RAIL) {
				continue;
			}
			int otherId = link.fromVillageId == needy.id ? link.toVillageId
				: (link.toVillageId == needy.id ? link.fromVillageId : -1);
			if (otherId < 0) {
				continue;
			}
			Optional<Village> donor = Villages.byId(state, otherId);
			if (donor.isEmpty()) {
				continue;
			}
			long surplus = donor.get().stockpile.count(Goods.WATER) - demand(donor.get());
			if (surplus <= 0) {
				continue;
			}
			long batch = Math.min(TRAIN_BATCH, Math.min(surplus, needed - delivered));
			if (batch > 0) {
				long taken = donor.get().stockpile.remove(Goods.WATER, batch);
				long left = needy.stockpile.add(Goods.WATER, taken);
				if (left > 0) {
					donor.get().stockpile.add(Goods.WATER, left);
				}
				delivered += taken - left;
				if (delivered >= needed) {
					break;
				}
			}
		}
		return delivered;
	}
}
