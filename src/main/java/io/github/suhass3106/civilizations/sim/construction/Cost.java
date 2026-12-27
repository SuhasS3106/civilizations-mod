package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;

public sealed interface Cost permits CoinsCost, GoodsCost {
	String good();

	long amount();

	long available(Village village);

	void pay(Village village);

	void giveBack(Village village);

	default boolean canPay(Village village) {
		return available(village) >= amount();
	}

	static boolean payAll(List<Cost> costs, Village village) {
		Village probe = village.copy();
		for (Cost cost : costs) {
			if (!cost.canPay(probe)) {
				return false;
			}
			cost.pay(probe);
		}
		costs.forEach(cost -> cost.pay(village));
		return true;
	}
}
