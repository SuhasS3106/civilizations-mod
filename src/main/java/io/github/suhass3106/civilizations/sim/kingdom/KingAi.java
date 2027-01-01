package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.sim.growth.OutpostNeeds;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.CampStep;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class KingAi {
	public static final double TAX_LOW = 0.75;
	public static final double TAX_NORMAL = 1.0;
	public static final double TAX_HIGH = 1.25;
	public static final double LOW_APPROVAL = 45;
	public static final double HIGH_APPROVAL = 70;
	public static final long TAX_HIGH_MAX_TREASURY = 100;
	public static final long FLAG_TREASURY = 800;
	public static final int FLAG_MAX_SETTLEMENTS = 8;
	public static final long FLAG_GAP_DAYS = 40;

	private KingAi() {
	}

	public static List<KingOrder> decide(CivWorldState state, Kingdom kingdom, KingView view, long day) {
		return decide(state, kingdom, view, day, KingdomSettings.defaults());
	}

	static List<KingOrder> decide(CivWorldState state, Kingdom kingdom, KingView view, long day, KingdomSettings settings) {
		Optional<Village> capital = Villages.byId(state, kingdom.capitalId);
		if (capital.isEmpty()) {
			return List.of();
		}
		List<KingOrder> orders = new ArrayList<>();
		for (int id : kingdom.villageIds) {
			Villages.byId(state, id).ifPresent(v -> orders.add(new KingOrder.SetTax(v.id, tax(v))));
		}
		int firstBuilders = wantsAnOutpost(state, kingdom, view) ? Claims.OUTPOST_BUILDERS : KingWork.FIRST_BUILDERS;
		for (int id : kingdom.villageIds) {
			Villages.byId(state, id).filter(v -> v.kind.has(VillageKind.Trait.HAS_CIVILIANS))
				.flatMap(v -> newTargets(v, view.config(), v.id == capital.get().id, campPlaces(state, v), firstBuilders))
				.ifPresent(orders::add);
		}
		KingBuildings.order(state, kingdom, view.topics(), day).ifPresent(orders::add);
		KingRail.order(state, kingdom, capital.get(), day, settings, view.rail())
			.filter(order -> !(order instanceof KingOrder.AskFor station)
				|| Villages.byId(state, station.villageId()).filter(place -> place.kind == VillageKind.OUTPOST
					|| GrowthNeeds.need(place, view.config()).isEmpty()).isPresent()
				&& orders.stream().noneMatch(wish -> wish instanceof KingOrder.AskFor other
					&& other.villageId() == station.villageId()))
			.ifPresent(orders::add);
		orders.addAll(KingRail.purchases(state, kingdom, day, settings));
		KingTrade.order(capital.get(), KingResearch.metalOfTheGoal(state, kingdom, view.topics())).ifPresent(orders::add);
		orders.addAll(KingTrade.goodOrders(capital.get()));
		KingResearch.order(state, kingdom, view.topics()).ifPresent(orders::add);
		for (int id : kingdom.villageIds) {
			Villages.byId(state, id).filter(Complexes::isComplex).filter(base -> base.constructionQueue.isEmpty())
				.ifPresent(base -> Stream.of(OutpostNeeds.BUNKHOUSE, Building.ARMY_CAMP, Building.WAREHOUSE)
					.filter(building -> !base.hasBuilding(building)).findFirst()
					.ifPresent(building -> orders.add(new KingOrder.AskFor(id, Need.WANTED_BUILDING, building))));
		}
		if (canPlantFlag(kingdom, capital.get(), day)) {
			if (kingdom.personality == Personality.AGGRESSIVE && view.baseSpot().isPresent()) {
				orders.add(new KingOrder.PlantFlag(capital.get().id, view.baseSpot().get(), VillageKind.COMPLEX));
			} else {
				view.flagSpot().ifPresent(pos -> orders.add(new KingOrder.PlantFlag(capital.get().id, pos)));
			}
		}
		return orders;
	}

	private static int campPlaces(CivWorldState state, Village parent) {
		return state.villages.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST && v.parentId != null && v.parentId == parent.id)
			.mapToInt(CampStep::openPlaces)
			.sum();
	}

	private static boolean wantsAnOutpost(CivWorldState state, Kingdom kingdom, KingView view) {
		return Stream.of(Kind.values()).anyMatch(kind -> KingBuildings.wantsADeposit(state, kingdom, view.topics(), kind));
	}

	private static Optional<KingOrder> newTargets(Village village, SimConfig config, boolean capital, int campPlaces,
			int firstBuilders) {
		Map<Job, Integer> targets = KingWork.targets(village, config, capital, campPlaces,
			capital ? firstBuilders : KingWork.FIRST_BUILDERS);
		return KingWork.differ(village, targets)
			? Optional.of(new KingOrder.SetTargets(village.id, targets))
			: Optional.empty();
	}

	static double tax(Village village) {
		double approval = village.approval.value();
		if (approval < LOW_APPROVAL) {
			return TAX_LOW;
		}
		if (approval > HIGH_APPROVAL && village.treasury.balance() < TAX_HIGH_MAX_TREASURY) {
			return TAX_HIGH;
		}
		return TAX_NORMAL;
	}

	static boolean canPlantFlag(Kingdom kingdom, Village capital, long day) {
		return kingdom.villageIds.size() < FLAG_MAX_SETTLEMENTS
			&& capital.treasury.balance() > FLAG_TREASURY
			&& day - kingdom.lastFlagDay >= FLAG_GAP_DAYS;
	}
}
