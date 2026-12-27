package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;

public record CoinsCost(long amount) implements Cost {
	@Override
	public String good() {
		return Goods.COINS;
	}

	@Override
	public long available(Village village) {
		return village.treasury.balance();
	}

	@Override
	public void pay(Village village) {
		if (!village.treasury.withdraw(amount)) {
			throw new IllegalStateException("cannot pay " + amount + " coins");
		}
	}

	@Override
	public void giveBack(Village village) {
		village.treasury.deposit(amount);
	}
}
