package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Village;

public sealed interface Cost permits CoinsCost {
	boolean canPay(Village village);

	void pay(Village village);
}
