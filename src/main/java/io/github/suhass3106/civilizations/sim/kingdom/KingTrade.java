package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.Optional;

public final class KingTrade {
	public static final long PRICE_OF_METAL = 20;
	public static final int METAL_IN_A_DAY = 10;
	public static final long ENOUGH_METAL = 200;
	public static final long RESERVE = 1000;

	private KingTrade() {
	}

	static Optional<KingOrder> order(Village capital) {
		boolean needsMetal = capital.stockpile.count(Goods.METAL) < ENOUGH_METAL;
		boolean isRich = capital.treasury.balance() >= RESERVE + PRICE_OF_METAL * METAL_IN_A_DAY;
		return needsMetal && isRich ? Optional.of(new KingOrder.BuyMetal(capital.id, METAL_IN_A_DAY)) : Optional.empty();
	}

	static void buy(Village village, int amount) {
		long withoutRoom = village.stockpile.add(Goods.METAL, amount);
		village.treasury.withdrawUpTo((amount - withoutRoom) * PRICE_OF_METAL);
	}
}
