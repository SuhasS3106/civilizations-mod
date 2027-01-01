package io.github.suhass3106.civilizations.sim.rail;

import static io.github.suhass3106.civilizations.sim.rail.DealScene.COINS;
import static io.github.suhass3106.civilizations.sim.rail.DealScene.SETTINGS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.RailCodecs;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Stage;
import com.mojang.serialization.JsonOps;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailDealsTest {
	private final DealScene scene = new DealScene();

	private long price(RailEdge edge) {
		return edge.quotes.getFirst().total();
	}

	@Test
	void theProposerCannotBuildTheLineAlone() {
		RailDeal deal = scene.propose();
		RailEdge edge = scene.route(deal, Set.of());
		assertInstanceOf(RailOrders.NotQuoted.class,
			RailOrders.confirm(scene.state, edge.id, 1, SETTINGS, scene.state.lastTick));
		assertEquals(COINS, scene.coins(scene.own));
		assertEquals(Stage.PROPOSED, deal.stage);
	}

	@Test
	void eachPartnerPaysItsShareBeforeTheWorkStarts() {
		RailDeal deal = scene.propose();
		RailEdge edge = scene.route(deal, Set.of());
		long price = price(edge);
		assertTrue(RailDeals.setShare(scene.state, deal.id, 2, 1, 30).isEmpty());
		assertTrue(RailDeals.accept(scene.state, deal.id, 1, SETTINGS).isEmpty());
		assertEquals(Stage.RUNNING, deal.stage);
		assertEquals(COINS - (price - price * 70 / 100), scene.coins(scene.own));
		assertEquals(COINS - price * 70 / 100, scene.coins(scene.theirs));
		assertEquals(EdgeStatus.BUILDING, edge.status);
	}

	@Test
	void aChangeNeedsTheAgreementOfThePartnersAgain() {
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		RailDeals.setShare(scene.state, deal.id, 2, 2, 20);
		assertFalse(deal.party(1).orElseThrow().agreed());
		assertTrue(deal.party(2).orElseThrow().agreed());
		assertEquals(80, deal.party(1).orElseThrow().share());
		assertEquals(COINS, scene.coins(scene.own));
	}

	@Test
	void nobodyPaysWhenOnePartnerCannot() {
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		scene.village(scene.theirs).treasury.withdrawUpTo(COINS);
		assertTrue(RailDeals.accept(scene.state, deal.id, 2, SETTINGS).isPresent());
		assertEquals(COINS, scene.coins(scene.own));
		assertEquals(Stage.PROPOSED, deal.stage);
	}

	@Test
	void aDealThatEndsEarlyGivesBackExactlyWhatWasNotUsed() {
		RailDeal deal = scene.propose();
		RailEdge edge = scene.route(deal, Set.of());
		long price = price(edge);
		RailDeals.setShare(scene.state, deal.id, 2, 1, 33);
		RailDeals.accept(scene.state, deal.id, 1, SETTINGS);
		long paidByUs = COINS - scene.coins(scene.own);
		long paidByThem = COINS - scene.coins(scene.theirs);
		edge.builtDistance = edge.length() * 0.3;
		long used = (long) Math.ceil(price * 0.3);
		long back = RailOrders.cancel(scene.state, edge.id);
		assertEquals(price - used, back);
		long toUs = scene.coins(scene.own) - (COINS - paidByUs);
		long toThem = scene.coins(scene.theirs) - (COINS - paidByThem);
		assertEquals(back, toUs + toThem);
		assertTrue(Math.abs(toUs - back * paidByUs / price) <= 1);
		assertTrue(scene.state.rail.deals.isEmpty());
	}

	@Test
	void anUntouchedLineGivesBackEverything() {
		RailEdge edge = scene.agreed();
		RailOrders.cancel(scene.state, edge.id);
		assertEquals(COINS, scene.coins(scene.own));
		assertEquals(COINS, scene.coins(scene.theirs));
		assertTrue(scene.state.rail.edge(edge.id).isEmpty());
	}

	@Test
	void aProposalEndsAfterThreeDays() {
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		RailDeals.step(scene.state, SETTINGS, scene.state.lastTick + 3 * Time.DAY - 1);
		assertEquals(1, scene.state.rail.deals.size());
		RailDeals.step(scene.state, SETTINGS, scene.state.lastTick + 3 * Time.DAY);
		assertTrue(scene.state.rail.deals.isEmpty());
		assertTrue(scene.state.rail.edge(deal.edgeId).isEmpty());
	}

	@Test
	void aDealNeedsPeace() {
		Wars.declare(scene.state, scene.us, scene.them, "test", 0);
		assertInstanceOf(RailOrders.Refused.class, RailDeals.propose(scene.state, scene.own, scene.theirs, false));
	}

	@Test
	void theKingdomOnTheRouteMustAgreeAndGetsItsPaymentWhenTheLineIsBuilt() {
		int village = scene.rails.station(500, 500, 1);
		scene.kingdom(3, village);
		DealScene.ruled(scene.state.kingdoms.getLast(), 3);
		RailDeal deal = scene.propose();
		RailEdge edge = scene.route(deal, Set.of(3));
		assertTrue(RailDeals.askFee(scene.state, deal.id, 3, 100).isEmpty());
		RailDeals.accept(scene.state, deal.id, 1, SETTINGS);
		assertEquals(Stage.PROPOSED, deal.stage);
		RailDeals.accept(scene.state, deal.id, 2, SETTINGS);
		assertEquals(Stage.RUNNING, deal.stage);
		assertEquals(COINS, scene.coins(village));
		edge.status = EdgeStatus.ACTIVE;
		edge.builtDistance = edge.length();
		RailDeals.step(scene.state, SETTINGS, 0);
		assertEquals(COINS + 100, scene.coins(village));
	}

	private void kingPartner() {
		scene.them.rulers.clear();
		scene.village(scene.own).stockpile.add(Goods.STEEL, 500);
	}

	@Test
	void aComputerKingAcceptsAFairProposalThatBringsGoods() {
		kingPartner();
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		RailDeals.step(scene.state, SETTINGS, 0);
		assertEquals(Stage.RUNNING, deal.stage);
	}

	@Test
	void aComputerKingAsksForASmallerShare() {
		kingPartner();
		RailDeal deal = scene.propose();
		RailEdge edge = scene.route(deal, Set.of());
		long price = price(edge);
		scene.village(scene.theirs).treasury.withdrawUpTo(COINS - 1000 - price / 5);
		RailDeals.step(scene.state, SETTINGS, 0);
		assertEquals(Stage.PROPOSED, deal.stage);
		assertTrue(deal.party(2).orElseThrow().share() <= 20);
		assertFalse(deal.party(1).orElseThrow().agreed());
	}

	@Test
	void aComputerKingRefusesAHostilePartner() {
		kingPartner();
		scene.them.relations.put(1, Relations.HOSTILE_AT);
		RailDeal deal = scene.propose();
		scene.route(deal, Set.of());
		RailDeals.step(scene.state, SETTINGS, 0);
		assertTrue(scene.state.rail.deals.isEmpty());
	}

	@Test
	void aSaveKeepsTheDeal() {
		scene.open();
		var saved = RailCodecs.NETWORK.encodeStart(JsonOps.INSTANCE, scene.state.rail).getOrThrow();
		assertEquals(scene.state.rail, RailCodecs.NETWORK.parse(JsonOps.INSTANCE, saved).getOrThrow());
	}
}
