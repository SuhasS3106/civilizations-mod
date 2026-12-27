package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import java.util.List;

public final class RepairPrice {
	private static final double ROUNDING_ERROR = 1e-9;

	private RepairPrice() {
	}

	public static List<Cost> of(List<Cost> construction, double share) {
		return construction.stream()
			.map(cost -> withAmount(cost, (long) Math.ceil(cost.amount() * share - ROUNDING_ERROR)))
			.filter(cost -> cost.amount() > 0).toList();
	}

	public static List<Cost> missing(List<Cost> price, Village payer) {
		return price.stream().filter(cost -> !cost.canPay(payer))
			.map(cost -> withAmount(cost, cost.amount() - cost.available(payer))).toList();
	}

	private static Cost withAmount(Cost cost, long amount) {
		return switch (cost) {
			case CoinsCost coins -> new CoinsCost(amount);
			case GoodsCost goods -> new GoodsCost(goods.good(), amount);
		};
	}
}
