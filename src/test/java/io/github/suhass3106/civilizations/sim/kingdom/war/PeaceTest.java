package io.github.suhass3106.civilizations.sim.kingdom.war;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace.Result;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer.Term;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PeaceTest {
	private static final long DAY = 24_000;

	private static final PlayerRef ARDEN_RULER = new PlayerRef(new UUID(0, 1));
	private static final PlayerRef BRENN_RULER = new PlayerRef(new UUID(0, 2));
	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Kingdom brenn = scene.kingdom("Brenn", 10);
	private final Kingdom corin = scene.kingdom("Corin", 10);
	private final Village town = scene.village(brenn, 10);
	private final War war = Wars.declare(state, arden, brenn, "land", 0);

	private Result demand(Term term) {
		return Peace.offer(state, new PeaceOffer(war.id, arden.id, brenn.id, brenn.id, List.of(term)), 1);
	}

	@Test
	void demandAboveTheScoreIsRefused() {
		war.score.put(arden.id, WarScore.SETTLEMENT - 1);
		assertEquals(Result.ABOVE_THE_SCORE, demand(Term.land(town.id)));
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
	}

	@Test
	void landInsideTheScoreChangesItsOwner() {
		war.score.put(arden.id, WarScore.SETTLEMENT);
		assertEquals(Result.ACCEPTED, demand(Term.land(town.id)));
		assertTrue(arden.villageIds.contains(town.id));
		assertFalse(brenn.villageIds.contains(town.id));
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
	}

	@Test
	void lastSettlementCannotBeDemanded() {
		war.score.put(brenn.id, WarScore.FULL);
		PeaceOffer offer = new PeaceOffer(war.id, brenn.id, arden.id, arden.id, List.of(Term.land(arden.capitalId)));
		assertEquals(Result.NOT_POSSIBLE, Peace.offer(state, offer, 1));
	}

	@Test
	void crownsArePaidOnce() {
		scene.capital(brenn).treasury.deposit(500);
		long before = scene.capital(arden).treasury.balance();
		long giver = scene.capital(brenn).treasury.balance();
		war.score.put(arden.id, 20);
		assertEquals(Result.ACCEPTED, demand(Term.crowns(300)));
		assertEquals(before + 300, scene.capital(arden).treasury.balance());
		assertEquals(giver - 300, scene.capital(brenn).treasury.balance());
	}

	@Test
	void goodsAreSentEachDayUntilTheLastDay() {
		scene.capital(brenn).stockpile.setCapacity(1000);
		scene.capital(arden).stockpile.setCapacity(1000);
		scene.capital(brenn).stockpile.add(Goods.METAL, 100);
		long before = scene.capital(arden).stockpile.count(Goods.METAL);
		long giverBefore = scene.capital(brenn).stockpile.count(Goods.METAL);
		war.score.put(arden.id, 20);
		assertEquals(Result.ACCEPTED, demand(Term.goods(Goods.METAL, 10, 3)));
		for (long day = 2; day < 10; day++) {
			Peace.daily(state, day);
		}
		assertEquals(before + 30, scene.capital(arden).stockpile.count(Goods.METAL));
		assertEquals(giverBefore - 30, scene.capital(brenn).stockpile.count(Goods.METAL), "the goods are not copied");
		assertTrue(state.military.records.tributes.isEmpty());
	}

	private void owesMetal(int lastDay) {
		Peace.accept(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1);
		scene.capital(brenn).stockpile.setCapacity(1000);
		scene.capital(arden).stockpile.setCapacity(1000);
		scene.capital(brenn).stockpile.remove(Goods.METAL, scene.capital(brenn).stockpile.count(Goods.METAL));
		state.military.records.tributes.add(new WarRecords.Tribute(brenn.id, arden.id, Goods.METAL, 10, lastDay));
		arden.rulers.add(ARDEN_RULER);
		brenn.rulers.add(BRENN_RULER);
	}

	private static List<String> news(Kingdom kingdom, PlayerRef reader) {
		return NewsNotice.take(reader, kingdom.pendingNotices).stream().map(NewsNotice::event).toList();
	}

	@Test
	void missedPaymentWarnsOnceAndStartsTheWarAgainAfterThreeDays() {
		owesMetal(20);
		Peace.daily(state, 5);
		assertEquals(List.of("payment_owed"), news(brenn, BRENN_RULER));
		assertEquals(List.of("payment_missed"), news(arden, ARDEN_RULER));
		Peace.daily(state, 6);
		Peace.daily(state, 7);
		assertTrue(brenn.pendingNotices.isEmpty());
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
		Peace.daily(state, 8);
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
		assertFalse(Peace.truce(state, arden.id, brenn.id, 8));
		assertTrue(state.military.records.tributes.isEmpty());
		assertEquals(List.of("war_for_our_debt"), news(brenn, BRENN_RULER));
		assertEquals(List.of("war_for_their_debt"), news(arden, ARDEN_RULER));
	}

	@Test
	void paymentInsideThreeDaysClosesTheMatter() {
		owesMetal(6);
		Peace.daily(state, 5);
		Peace.daily(state, 6);
		scene.capital(brenn).stockpile.add(Goods.METAL, 10);
		Peace.daily(state, 7);
		assertEquals(0, scene.capital(brenn).stockpile.count(Goods.METAL));
		Peace.daily(state, 8);
		Peace.daily(state, 9);
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
		assertTrue(state.military.records.tributes.isEmpty());
	}

	@Test
	void partOfAPaymentIsAMissedPayment() {
		owesMetal(20);
		scene.capital(brenn).stockpile.add(Goods.METAL, 9);
		Peace.daily(state, 5);
		assertEquals(0, scene.capital(brenn).stockpile.count(Goods.METAL));
		assertTrue(state.military.records.tributes.getFirst().isMissed());
	}

	@Test
	void fullStockpileOfTheReceiverIsNotAMissedPayment() {
		owesMetal(20);
		scene.capital(brenn).stockpile.add(Goods.METAL, 10);
		scene.capital(arden).stockpile.setCapacity(0);
		Peace.daily(state, 5);
		assertFalse(state.military.records.tributes.getFirst().isMissed());
		assertEquals(10, scene.capital(brenn).stockpile.count(Goods.METAL));
	}

	@Test
	void npcKingAcceptsAFairOffer() {
		assertEquals(Result.ACCEPTED, Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1));
	}

	@Test
	void npcKingWhoWinsRefusesAnEmptyOffer() {
		war.score.put(brenn.id, 30);
		assertEquals(Result.REFUSED, Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1));
	}

	@Test
	void playerKingDecidesLater() {
		brenn.rulers.add(new PlayerRef(new UUID(0, 5)));
		PeaceOffer offer = PeaceOffer.white(war.id, arden.id, brenn.id);
		assertEquals(Result.SENT, Peace.offer(state, offer, 1));
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
		assertEquals(Result.ACCEPTED, Peace.accept(state, offer, 2));
		assertTrue(state.military.records.offers.isEmpty());
	}

	@Test
	void peaceLasts20Days() {
		Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1);
		assertTrue(Peace.truce(state, arden.id, brenn.id, 20));
		assertFalse(Peace.truce(state, arden.id, brenn.id, 21));
	}

	@Test
	void earlyAttackCostsTrustWithAllKingdoms() {
		Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1);
		Wars.declare(state, arden, brenn, "land", 5 * DAY);
		assertEquals(Peace.BROKEN_TRUST, Relations.eventsTotal(brenn, arden.id));
		assertEquals(Peace.BROKEN_TRUST, Relations.eventsTotal(corin, arden.id));
	}

	@Test
	void lateAttackCostsNoTrust() {
		Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1);
		Wars.declare(state, arden, brenn, "land", 30 * DAY);
		assertEquals(0, Relations.eventsTotal(corin, arden.id));
	}

	@Test
	void peaceEndsTheWarForAllies() {
		war.defenders.add(corin.id);
		Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1);
		assertFalse(Wars.atWar(state, arden.id, corin.id));
		assertTrue(Peace.truce(state, corin.id, arden.id, 2));
	}

	@Test
	void peaceInOneWarKeepsTheOtherWar() {
		Wars.declare(state, corin, arden, "revenge", 0);
		Peace.offer(state, PeaceOffer.white(war.id, arden.id, brenn.id), 1);
		assertTrue(Wars.atWar(state, corin.id, arden.id));
	}

	@Test
	void losingNpcKingPaysForPeace() {
		scene.capital(brenn).treasury.deposit(5000);
		war.score.put(arden.id, KingPeace.LOSES_AT);
		kings(3);
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
	}

	private void kings(long day) {
		KingPeace.daily(state, TestCatalogs.real(), day);
	}

	@Test
	void npcKingsContinueAFreshWar() {
		kings(3);
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
		kings(KingPeace.TIRED_AFTER_DAYS);
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
	}

	@Test
	void kingAsksAKingdomOfALaterEraForPeaceSoon() {
		kings(KingPeace.TIRED_OF_A_LATER_ERA_AFTER_DAYS);
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
		brenn.era = "gunpowder";
		kings(KingPeace.TIRED_OF_A_LATER_ERA_AFTER_DAYS);
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
	}

	@Test
	void playerIsAskedOnlyOnce() {
		arden.rulers.add(new PlayerRef(new UUID(0, 6)));
		war.score.put(arden.id, KingPeace.LOSES_AT);
		kings(3);
		kings(4);
		assertEquals(1, state.military.records.offers.size());
		assertEquals(1, arden.pendingNotices.size());
	}

	@Test
	void goodsThatTheGiverDoesNotHaveAreNotPossible() {
		war.score.put(brenn.id, 30);
		for (Term term : List.of(Term.goods("nothing:at_all", 100_000, 30), Term.goods(Goods.METAL, 100_000, 30))) {
			PeaceOffer offer = new PeaceOffer(war.id, arden.id, brenn.id, arden.id, List.of(term));
			assertEquals(Result.NOT_POSSIBLE, Peace.offer(state, offer, 1));
		}
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
	}
}
