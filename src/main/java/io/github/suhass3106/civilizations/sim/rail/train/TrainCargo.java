package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.KingTrade;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.KingSupply;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.ToLongFunction;

public final class TrainCargo {
	private TrainCargo() {
	}

	public static long reserve(Village village, SimConfig config) {
		return config.growthFoodBufferDays() * DailyStep.foodConsumption(village, config);
	}

	public static int load(CivWorldState state, Village origin, TrainState train, SimConfig config,
			RailSettings settings) {
		if (isAbroad(state, train, origin)) {
			return 0;
		}
		long food = Math.max(0, Math.min(Math.min(origin.food - reserve(origin, config),
			foodNeeded(ownStops(state, origin, train), config) - train.food),
			train.count(CarKind.WAGON) * settings.wagonFood() - train.food));
		origin.food -= food;
		train.food += food;
		long items = 0;
		for (Map.Entry<String, Long> goods : goodsToLoad(state, origin, train, settings).entrySet()) {
			long taken = origin.stockpile.remove(goods.getKey(), goods.getValue());
			train.cargo.merge(goods.getKey(), taken, Long::sum);
			items += taken;
		}
		if (train.goodsAt == origin.id && !waiting(state, origin, train, settings)) {
			train.goodsAt = TrainState.NONE;
		}
		if (origin.kind == VillageKind.OUTPOST) {
			origin.goodsMovedThisWeek += (int) items;
		}
		return (int) Math.min(Integer.MAX_VALUE, items + food);
	}

	public static boolean waiting(CivWorldState state, Village origin, TrainState train, RailSettings settings) {
		if (isAbroad(state, train, origin)) {
			return false;
		}
		TrainState empty = new TrainState(train.id, train.villageId, train.service, train.atNode, train.cars);
		empty.orders.putAll(train.orders);
		return !goodsToLoad(state, origin, empty, settings).isEmpty();
	}

	static Map<String, Long> goodsToLoad(CivWorldState state, Village origin, TrainState train,
			RailSettings settings) {
		Map<String, Long> goods = new TreeMap<>();
		long space = train.count(CarKind.WAGON) * settings.wagonItems() - carried(train);
		for (Map.Entry<String, Long> order : train.orders.entrySet()) {
			space -= put(goods, order.getKey(),
				Math.min(Math.min(order.getValue(), space), origin.stockpile.count(order.getKey())));
		}
		if (origin.kind == VillageKind.OUTPOST) {
			addWhatTownsNeed(goods, state, origin, train, space);
		}
		addWhatForeignTownsBuy(goods, state, origin, train, space);
		return goods;
	}

	private static void addWhatForeignTownsBuy(Map<String, Long> goods, CivWorldState state, Village origin,
			TrainState train, long space) {
		List<Village> buyers = townsAmong(foreignStops(state, origin, train));
		List<Village> own = ownStops(state, origin, train);
		long left = space - goods.values().stream().mapToLong(Long::longValue).sum();
		for (Map.Entry<String, Long> stored : new TreeMap<>(origin.stockpile.counts()).entrySet()) {
			String good = stored.getKey();
			long onBoard = goods.getOrDefault(good, 0L);
			if (!Goods.WATER.equals(good) && own.stream().noneMatch(stop -> KingSupply.shortfall(stop, good) > 0)) {
				left -= put(goods, good, Math.min(
					Math.min(stored.getValue() - KingSupply.enough(origin) - onBoard, left),
					demand(buyers, good) - onBoard - train.cargo.getOrDefault(good, 0L)));
			}
		}
	}

	private static long demand(List<Village> buyers, String good) {
		return buyers.stream()
			.mapToLong(town -> Math.min(town.stockpile.room(), KingSupply.shortfall(town, good))).sum();
	}

	static boolean isAbroad(CivWorldState state, TrainState train, Village stop) {
		Optional<Kingdom> own = Kingdoms.of(state, train.villageId);
		Optional<Kingdom> there = Kingdoms.of(state, stop.id);
		return own.isPresent() && there.isPresent() && own.get() != there.get();
	}

	private static List<Village> ownStops(CivWorldState state, Village here, TrainState train) {
		return otherStops(state, here, train).stream().filter(stop -> !isAbroad(state, train, stop)).toList();
	}

	private static List<Village> foreignStops(CivWorldState state, Village here, TrainState train) {
		return otherStops(state, here, train).stream().filter(stop -> isAbroad(state, train, stop)).toList();
	}

	private static void addWhatTownsNeed(Map<String, Long> goods, CivWorldState state, Village origin,
			TrainState train, long space) {
		List<Village> towns = townsAmong(ownStops(state, origin, train));
		long ordered = goods.values().stream().mapToLong(Long::longValue).sum();
		long room = towns.stream().mapToLong(town -> town.stockpile.room()).sum();
		long left = Math.min(space, room - carried(train) - ordered);
		for (Map.Entry<String, Long> stored : new TreeMap<>(origin.stockpile.counts()).entrySet()) {
			String good = stored.getKey();
			long onBoard = goods.getOrDefault(good, 0L);
			long needed = towns.stream()
				.mapToLong(town -> Math.min(town.stockpile.room(), KingSupply.wantsFromACamp(state, town, good))).sum();
			if (!Goods.WATER.equals(good)) {
				left -= put(goods, good, Math.min(Math.min(stored.getValue() - onBoard, left),
					needed - onBoard - train.cargo.getOrDefault(good, 0L)));
			}
		}
	}

	private static long put(Map<String, Long> goods, String good, long amount) {
		if (amount <= 0) {
			return 0;
		}
		goods.merge(good, amount, Long::sum);
		return amount;
	}

	private static long carried(TrainState train) {
		return train.cargo.values().stream().mapToLong(Long::longValue).sum();
	}

	private static List<Village> otherStops(CivWorldState state, Village here, TrainState train) {
		return train.service.stops().stream().distinct().filter(stop -> stop != here.id)
			.map(stop -> Villages.byId(state, stop)).flatMap(Optional::stream).toList();
	}

	private static List<Village> townsAmong(List<Village> stops) {
		return stops.stream().filter(stop -> stop.kind == VillageKind.SETTLEMENT).toList();
	}

	private static long foodNeeded(List<Village> stops, SimConfig config) {
		return stops.stream().mapToLong(stop -> Math.max(0, reserve(stop, config) - stop.food)).sum();
	}

	public static int unload(CivWorldState state, Village stop, TrainState train, SimConfig config) {
		if (isAbroad(state, train, stop)) {
			return sell(state, stop, train);
		}
		List<Village> later = ownStops(state, stop, train);
		List<Village> buyers = townsAmong(foreignStops(state, stop, train));
		long food = foodNeeded(later, config) == 0 ? train.food
			: Math.min(train.food, foodNeeded(List.of(stop), config));
		return unload(stop, train, food, good -> {
			if (demand(buyers, good) > 0) {
				return KingSupply.shortfall(stop, good);
			}
			boolean isForALaterTown = !train.orders.containsKey(good) && townsAmong(later).stream()
				.anyMatch(town -> KingSupply.wantsFromACamp(state, town, good) > 0);
			if (!isForALaterTown) {
				return Long.MAX_VALUE;
			}
			return stop.kind == VillageKind.SETTLEMENT ? KingSupply.wantsFromACamp(state, stop, good) : 0;
		});
	}

	private static int sell(CivWorldState state, Village buyer, TrainState train) {
		Optional<Village> seller = Villages.byId(state, train.villageId);
		long sold = 0;
		for (String good : new ArrayList<>(train.cargo.keySet())) {
			long price = KingTrade.marketPrice(good);
			long wanted = Math.min(Math.min(train.cargo.get(good), KingSupply.shortfall(buyer, good)),
				Math.min(buyer.stockpile.room(), buyer.treasury.balance() / price));
			if (wanted <= 0 || seller.isEmpty()) {
				continue;
			}
			long accepted = wanted - buyer.stockpile.add(good, wanted);
			seller.get().treasury.deposit(buyer.treasury.withdrawUpTo(accepted * price));
			train.cargo.merge(good, -accepted, Long::sum);
			train.cargo.remove(good, 0L);
			sold += accepted;
		}
		return (int) Math.min(Integer.MAX_VALUE, sold);
	}

	static int unloadEverything(Village stop, TrainState train) {
		return unload(stop, train, train.food, good -> Long.MAX_VALUE);
	}

	private static int unload(Village stop, TrainState train, long food, ToLongFunction<String> wanted) {
		long moved = food;
		stop.food += food;
		train.food -= food;
		double ratio = storageRatio(stop);
		for (String item : new ArrayList<>(train.cargo.keySet())) {
			long amount = train.cargo.get(item);
			long here = Math.min(amount, wanted.applyAsLong(item));
			long allowed = ratio >= 1.0 ? here : (long) (here * ratio);
			long accepted = allowed - stop.stockpile.add(item, allowed);
			moved += accepted;
			long leftOnTrain = amount - accepted;
			if (leftOnTrain > 0) {
				train.cargo.put(item, leftOnTrain);
			} else {
				train.cargo.remove(item);
			}
		}
		return (int) Math.min(Integer.MAX_VALUE, moved);
	}

	private static double storageRatio(Village village) {
		long totalStorage = 0;
		double staffedStorage = 0;
		for (Building b : village.buildings) {
			Effects effects = village.buildingEffects.get(b.id());
			if (effects != null && effects.storage() > 0) {
				totalStorage += effects.storage();
				staffedStorage += effects.storage() * Staffing.ratio(village, b.id());
			}
		}
		return totalStorage == 0 ? 1.0 : staffedStorage / totalStorage;
	}
}
