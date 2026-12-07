package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;

public record CoinsCost(long amount) implements Cost {
	@Override
	public boolean canPay(Village village) {
		return village.treasury.balance() >= amount;
	}

	@Override
	public void pay(Village village) {
		if (!village.treasury.withdraw(amount)) {
			throw new IllegalStateException("cannot pay " + amount + " coins");
		}
	}
}
