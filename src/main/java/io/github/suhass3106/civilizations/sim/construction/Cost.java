package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public sealed interface Cost permits CoinsCost, GoodsCost {
	String good();

	long amount();

	long available(Village village);

	void pay(Village village);

	void giveBack(Village village);

	default boolean canPay(Village village) {
		return available(village) >= amount();
	}

	static boolean canPayAll(List<Cost> costs, Village village) {
		Map<String, Long> total = new HashMap<>();
		costs.forEach(cost -> total.merge(cost.good(), cost.amount(), Long::sum));
		return costs.stream().allMatch(cost -> cost.available(village) >= total.get(cost.good()));
	}

	static boolean payAll(List<Cost> costs, Village village) {
		if (!canPayAll(costs, village)) {
			return false;
		}
		costs.forEach(cost -> cost.pay(village));
		return true;
	}

	static void giveBackAll(List<Cost> costs, Village village) {
		costs.forEach(cost -> cost.giveBack(village));
	}
}
