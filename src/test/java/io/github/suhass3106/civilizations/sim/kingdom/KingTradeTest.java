package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class KingTradeTest {
	@Test
	void npcKingBuysNeededGoodsInDailyDecisions() {
		CivWorldState state = new CivWorldState();
		Village buyerCap = new Village(1, "Buyer", new Pos(0, 64, 0), 1L);
		buyerCap.stockpile.add(Goods.METAL, KingTrade.ENOUGH_METAL);
		buyerCap.treasury.deposit(KingTrade.RESERVE + 1000);
		Village sellerCap = new Village(2, "Seller", new Pos(200, 64, 0), 2L);
		sellerCap.stockpile.add(Goods.FABRIC, 100);
		state.villages.add(buyerCap);
		state.villages.add(sellerCap);

		Kingdom buyer = new Kingdom(1);
		buyer.capitalId = buyerCap.id;
		buyer.villageIds.add(buyerCap.id);
		Kingdom seller = new Kingdom(2);
		seller.capitalId = sellerCap.id;
		seller.villageIds.add(sellerCap.id);
		state.kingdoms.add(buyer);
		state.kingdoms.add(seller);

		KingOrders.daily(state, 1, SimConfig.defaults(), KingdomSettings.defaults());

		assertEquals(KingTrade.GOOD_IN_A_DAY, buyerCap.stockpile.count(Goods.FABRIC));
		assertTrue(buyerCap.treasury.balance() >= KingTrade.RESERVE);
	}

	@Test
	void npcKingRespectsMoneyReserveWhenTradingGoods() {
		CivWorldState state = new CivWorldState();
		Village buyerCap = new Village(1, "Buyer", new Pos(0, 64, 0), 1L);
		buyerCap.stockpile.add(Goods.METAL, KingTrade.ENOUGH_METAL);
		buyerCap.treasury.deposit(KingTrade.RESERVE);
		Village sellerCap = new Village(2, "Seller", new Pos(200, 64, 0), 2L);
		sellerCap.stockpile.add(Goods.FABRIC, 100);
		state.villages.add(buyerCap);
		state.villages.add(sellerCap);

		Kingdom buyer = new Kingdom(1);
		buyer.capitalId = buyerCap.id;
		buyer.villageIds.add(buyerCap.id);
		Kingdom seller = new Kingdom(2);
		seller.capitalId = sellerCap.id;
		seller.villageIds.add(sellerCap.id);
		state.kingdoms.add(buyer);
		state.kingdoms.add(seller);

		KingOrders.daily(state, 1, SimConfig.defaults(), KingdomSettings.defaults());

		assertEquals(0, buyerCap.stockpile.count(Goods.FABRIC));
		assertEquals(KingTrade.RESERVE, buyerCap.treasury.balance());
	}
}
