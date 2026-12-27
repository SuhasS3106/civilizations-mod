package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;

public record GoodsCost(String good, long amount) implements Cost {
	@Override
	public long available(Village village) {
		return village.stockpile.count(good);
	}

	@Override
	public void pay(Village village) {
		if (available(village) < amount) {
			throw new IllegalStateException("cannot pay " + amount + " " + good);
		}
		village.stockpile.remove(good, amount);
	}

	@Override
	public void giveBack(Village village) {
		village.stockpile.giveBack(good, amount);
	}
}
