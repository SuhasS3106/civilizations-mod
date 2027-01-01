package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.rail.DealScene;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KingDealsTest {
	private final DealScene scene = new DealScene();

	@Test
	void aKingOffersTradeAtThirtyAndWaitsForThePrice() {
		scene.us.rulers.clear();
		scene.village(scene.own).stockpile.add(Goods.STEEL, 500);
		scene.us.relations.put(2, 30);
		scene.them.relations.put(1, 29);
		KingOrders.daily(scene.state, 1, SimConfig.defaults(), KingdomSettings.defaults());
		assertTrue(scene.state.rail.deals.isEmpty());
		scene.them.relations.put(1, 30);
		KingOrders.daily(scene.state, 2, SimConfig.defaults(), KingdomSettings.defaults());
		RailDeal deal = scene.state.rail.deals.getFirst();
		assertTrue(scene.state.rail.surveys.contains(deal.edgeId));
		scene.route(deal, Set.of());
		RailDeals.step(scene.state, DealScene.SETTINGS, 0);
		assertTrue(deal.party(scene.us.id).orElseThrow().agreed());
		assertEquals(RailDeal.Stage.PROPOSED, deal.stage);
	}

	@Test
	void aKingCanOpenALineButRefusePassageForOneWar() {
		RailDeal deal = scene.propose();
		assertTrue(KingDeals.vote(scene.state, deal, scene.them, true).agrees());
		assertEquals(new KingOrder.Passage(3, false), KingDeals.passage(scene.them, scene.us.id, 3));
		scene.them.relations.put(scene.us.id, Relations.TRADE_AT);
		assertEquals(new KingOrder.Passage(4, true), KingDeals.passage(scene.them, scene.us.id, 4));
	}

	@Test
	void aKingRefusesWhenNeitherStationHasGoodsToSell() {
		scene.them.rulers.clear();
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		RailDeals.step(scene.state, DealScene.SETTINGS, 0);
		assertTrue(scene.state.rail.deals.isEmpty());
	}

	@Test
	void twoKingsDoNotKeepSendingBackAnImpossibleSplit() {
		scene.us.rulers.clear();
		scene.them.rulers.clear();
		scene.village(scene.own).stockpile.add(Goods.STEEL, 500);
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		scene.village(scene.own).treasury.withdrawUpTo(DealScene.COINS - KingTrade.RESERVE - 1);
		scene.village(scene.theirs).treasury.withdrawUpTo(DealScene.COINS - KingTrade.RESERVE - 1);
		RailDeals.step(scene.state, DealScene.SETTINGS, 0);
		assertTrue(scene.state.rail.deals.isEmpty());
	}

	@Test
	void aKingOffersTheHighestPercentageHeCanPayEvenAboveHalf() {
		scene.them.rulers.clear();
		scene.village(scene.own).stockpile.add(Goods.STEEL, 500);
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		RailDeals.setShare(scene.state, deal.id, scene.us.id, scene.them.id, 85);
		long available = RailDeals.total(scene.state, deal) * 73 / 100;
		scene.village(scene.theirs).treasury.withdrawUpTo(DealScene.COINS - KingTrade.RESERVE - available);
		RailDeals.step(scene.state, DealScene.SETTINGS, 0);
		assertEquals(73, deal.party(scene.them.id).orElseThrow().share());
		assertEquals(available, RailDeals.due(scene.state, deal, scene.them.id));
	}
}
