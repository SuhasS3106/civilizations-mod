package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;

public final class GrowthNeeds {
	private GrowthNeeds() {
	}

	public static boolean allowed(Village v, SimConfig c) {
		return v.autoGrowth
			&& v.buildings.stream().anyMatch(b -> Building.TOWN_HALL.equals(b.definitionId()))
			&& (v.growthJobId == null || v.constructionQueue.stream().noneMatch(j -> j.id == v.growthJobId))
			&& v.approval.value() >= c.strikeThreshold();
	}

	public static Optional<BuildingDefinition> definitionFor(Village v, Need need,
			Collection<BuildingDefinition> definitions) {
		return definitions.stream()
			.filter(d -> d.level(1).map(l -> gives(v, need, d.id(), l.effects()) && l.requires().stream().allMatch(r -> r.isMet(v)))
				.orElse(false))
			.min(Comparator.comparingLong((BuildingDefinition d) -> coinCost(d.levels().get(0)))
				.thenComparing(BuildingDefinition::id));
	}

	public static Optional<Building> toUpgrade(Village v, Need need) {
		return v.buildings.stream()
			.filter(building -> need.fromTheKing && gives(v, need, building.definitionId(), Effects.NONE))
			.min(Comparator.comparingInt(Building::id));
	}

	public static boolean affordable(Village v, LevelDefinition level, SimConfig c) {
		return level.cost().stream().allMatch(cost -> cost.canPay(v))
			&& v.treasury.balance() - coinCost(level) >= c.growthReserve();
	}

	private static boolean gives(Village v, Need need, String definitionId, Effects effects) {
		return switch (need) {
			case FOOD -> effects.foodPerDay() > 0;
			case BEDS -> effects.beds() > 0;
			case STORAGE -> effects.storage() > 0;
			case KNOWLEDGE -> Knowledge.LIBRARY.equals(definitionId);
			case SOLDIERS -> Building.ARMY_CAMP.equals(definitionId);
			case HORSES -> Building.STABLE.equals(definitionId);
			case SIEGE -> Building.SIEGE_WORKSHOP.equals(definitionId);
			case WANTED_BUILDING -> definitionId.equals(v.wantedBuilding);
		};
	}

	private static long coinCost(LevelDefinition level) {
		return level.cost().stream().filter(c -> Goods.COINS.equals(c.good())).mapToLong(Cost::amount).sum();
	}

	private static boolean anyoneCanFarm(Village v) {
		return v.citizens.stream().anyMatch(c -> c.livingAdult() && c.job != Job.TRADER);
	}

	public static Optional<Need> need(Village v, SimConfig c) {
		return need(v, c, false);
	}

	public static Optional<Need> need(Village v, SimConfig c, boolean servicesMissing) {
		if (!allowed(v, c)) {
			return Optional.empty();
		}
		long consumption = DailyStep.foodConsumption(v, c);
		if (anyoneCanFarm(v) && DailyStep.foodProduction(v, c) <= consumption
			&& v.food < c.growthFoodBufferDays() * consumption) {
			return Optional.of(Need.FOOD);
		}
		if (!servicesMissing && DailyStep.freeBeds(v) < c.growthFreeBeds()) {
			return Optional.of(Need.BEDS);
		}
		long capacity = v.stockpile.capacity();
		if (capacity > 0 && v.stockpile.total() >= c.growthStorageFraction() * capacity) {
			return Optional.of(Need.STORAGE);
		}
		return Optional.empty();
	}
}
