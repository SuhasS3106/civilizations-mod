package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.ArrayList;
import java.util.Map;

public final class TrainCargo {
	private TrainCargo() {
	}

	public static long reserve(Village village, SimConfig config) {
		return config.growthFoodBufferDays() * DailyStep.foodConsumption(village, config);
	}

	public static int load(Village origin, Village destination, TrainState train, SimConfig config,
			RailSettings settings) {
		long wagons = train.count(CarKind.WAGON);
		long food = Math.max(0, Math.min(Math.min(origin.food - reserve(origin, config),
			reserve(destination, config) - destination.food), wagons * settings.wagonFood() - train.food));
		origin.food -= food;
		train.food += food;
		long space = wagons * settings.wagonItems() - train.cargo.values().stream().mapToLong(Long::longValue).sum();
		long items = 0;
		for (Map.Entry<String, Long> order : train.orders.entrySet()) {
			long want = Math.min(order.getValue(), Math.max(0, space));
			long taken = origin.stockpile.remove(order.getKey(), want);
			if (taken > 0) {
				train.cargo.merge(order.getKey(), taken, Long::sum);
				space -= taken;
				items += taken;
			}
		}
		return (int) Math.min(Integer.MAX_VALUE, items + food);
	}

	public static int unload(Village destination, TrainState train) {
		long moved = train.food;
		destination.food += train.food;
		train.food = 0;
		for (String item : new ArrayList<>(train.cargo.keySet())) {
			long amount = train.cargo.get(item);
			long rest = destination.stockpile.add(item, amount);
			moved += amount - rest;
			if (rest > 0) {
				train.cargo.put(item, rest);
			} else {
				train.cargo.remove(item);
			}
		}
		return (int) Math.min(Integer.MAX_VALUE, moved);
	}
}
