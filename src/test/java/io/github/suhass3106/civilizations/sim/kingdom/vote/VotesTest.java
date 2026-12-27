package io.github.suhass3106.civilizations.sim.kingdom.vote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.war.PeaceOffer;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VotesTest {
	private static final long NOW = 10_000_000_000L;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;

	private static PlayerRef player(int id) {
		return new PlayerRef(new UUID(0, id));
	}

	private Kingdom playerKingdom(String name, PlayerRef ruler, PlayerRef... others) {
		Kingdom k = scene.kingdom(name, 6);
		k.rulers.add(ruler);
		k.memberLastSeen.put(ruler, NOW);
		for (PlayerRef other : others) {
			k.memberLastSeen.put(other, NOW);
			Roles.appoint(state, new Appointment(k.id, other, Role.MEMBER, Optional.empty()));
		}
		return k;
	}

	@Test
	void oneMemberDecidesAtOnce() {
		PlayerRef ruler = player(1);
		Kingdom a = playerKingdom("Arden", ruler);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.OpenResult result = Votes.open(state, a.id, ruler, Vote.Subject.WAR, b.id,
			Optional.empty(), List.of(), 100L, NOW);
		Votes.DecidedImmediately decided = assertInstanceOf(Votes.DecidedImmediately.class, result);
		assertTrue(decided.passed());
		assertTrue(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void moreYesThanNoStartsTheWar() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		PlayerRef p3 = player(3);
		Kingdom a = playerKingdom("Arden", p1, p2, p3);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW));
		assertFalse(Wars.atWar(state, a.id, b.id));
		assertTrue(Votes.cast(state, opened.vote().id(), p2, Ballot.YES));
		assertTrue(Votes.cast(state, opened.vote().id(), p3, Ballot.NO));
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertTrue(closed.getFirst().passed());
		assertTrue(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void tieMeansNoWar() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		Kingdom a = playerKingdom("Arden", p1, p2);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW));
		assertTrue(Votes.cast(state, opened.vote().id(), p2, Ballot.NO));
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertFalse(closed.getFirst().passed());
		assertFalse(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void rulerBreaksATieForPeace() {
		PlayerRef ruler = player(1);
		PlayerRef member = player(2);
		Kingdom a = playerKingdom("Arden", ruler, member);
		Kingdom b = scene.kingdom("Beren", 6);
		Wars.declare(state, a, b, "test", 0L);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, ruler, Vote.Subject.PEACE, b.id, Optional.empty(), List.of(), 100L, NOW));
		assertTrue(Votes.cast(state, opened.vote().id(), member, Ballot.NO));
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertTrue(closed.getFirst().passed());
		assertFalse(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void tooFewVotesMeansNo() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		PlayerRef p3 = player(3);
		PlayerRef p4 = player(4);
		Kingdom a = playerKingdom("Arden", p1, p2, p3, p4);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW);
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertFalse(closed.getFirst().passed());
		assertFalse(Wars.atWar(state, a.id, b.id));
	}

	private boolean warAfterOneVoteOfFour(long clock) {
		Kingdom a = playerKingdom("Arden", player(1), player(2), player(3), player(4));
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.open(state, a.id, player(1), Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 0L, NOW);
		Simulation simulation = new Simulation(SimConfig.defaults());
		simulation.setClock(() -> clock);
		simulation.advance(state, Votes.DURATION_TICKS);
		assertTrue(state.military.records.votes.isEmpty());
		return Wars.atWar(state, a.id, b.id);
	}

	@Test
	void theSimulationCountsActiveMembersWithItsClock() {
		assertFalse(warAfterOneVoteOfFour(NOW));
	}

	@Test
	void theSimulationForgetsMembersWhoAreAwayForLong() {
		assertTrue(warAfterOneVoteOfFour(NOW + 2 * Votes.ACTIVE_WINDOW_MILLIS));
	}

	@Test
	void voteEndsEarly() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		PlayerRef p3 = player(3);
		Kingdom a = playerKingdom("Arden", p1, p2, p3);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW));
		assertTrue(Votes.cast(state, opened.vote().id(), p2, Ballot.YES));
		List<Vote.Outcome> closed = Votes.step(state, 120L, NOW);
		assertEquals(1, closed.size());
		assertTrue(closed.getFirst().passed());
		assertTrue(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void changedVoteCountsOnce() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		PlayerRef p3 = player(3);
		Kingdom a = playerKingdom("Arden", p1, p2, p3);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW));
		assertTrue(Votes.cast(state, opened.vote().id(), p2, Ballot.YES));
		assertTrue(Votes.cast(state, opened.vote().id(), p2, Ballot.NO));
		assertTrue(Votes.cast(state, opened.vote().id(), p3, Ballot.NO));
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertFalse(closed.getFirst().passed());
		assertFalse(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void playerWhoLeftDoesNotCount() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		PlayerRef p3 = player(3);
		Kingdom a = playerKingdom("Arden", p1, p2, p3);
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW));
		assertTrue(Votes.cast(state, opened.vote().id(), p2, Ballot.YES));
		assertTrue(Votes.cast(state, opened.vote().id(), p3, Ballot.NO));
		Members.leave(state, a.id, p2);
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertFalse(closed.getFirst().passed());
		assertFalse(Wars.atWar(state, a.id, b.id));
	}

	@Test
	void secondVoteOnTheSameSubjectIsRefused() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		Kingdom a = playerKingdom("Arden", p1, p2);
		Kingdom b = scene.kingdom("Beren", 6);
		assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 100L, NOW));
		Votes.Refused refused = assertInstanceOf(Votes.Refused.class,
			Votes.open(state, a.id, p2, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 120L, NOW));
		assertEquals("duplicate_vote", refused.reason());
	}

	@Test
	void defenceNeedsNoVote() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		Kingdom a = playerKingdom("Arden", p1, p2);
		Kingdom b = scene.kingdom("Beren", 6);
		War war = Wars.declare(state, b, a, "attack", 100L);
		assertTrue(war.defenders.contains(a.id));
		assertTrue(Wars.atWar(state, a.id, b.id));
		assertTrue(state.military.records.votes.isEmpty());
	}

	@Test
	void absentRulerIsReplaced() {
		PlayerRef oldRuler = player(1);
		PlayerRef p2 = player(2);
		PlayerRef p3 = player(3);
		Kingdom a = playerKingdom("Arden", oldRuler, p2, p3);
		a.memberLastSeen.put(oldRuler, NOW - Votes.ABSENT_RULER_MILLIS - 1000L);
		assertTrue(Votes.rulerAbsent(a, NOW));
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p2, Vote.Subject.RULER, 0, Optional.of(p2), List.of(), 100L, NOW));
		assertTrue(Votes.cast(state, opened.vote().id(), p3, Ballot.YES));
		List<Vote.Outcome> closed = Votes.step(state, 100L + Votes.DURATION_TICKS, NOW);
		assertEquals(1, closed.size());
		assertTrue(closed.getFirst().passed());
		assertTrue(a.rulers.contains(p2));
		assertFalse(a.rulers.contains(oldRuler));
	}

	@Test
	void voteSurvivesSaveAndLoad() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		Kingdom a = playerKingdom("Arden", p1, p2);
		Kingdom b = scene.kingdom("Beren", 6);
		Wars.declare(state, a, b, "test", 0L);
		Votes.Opened opened = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.PEACE, b.id, Optional.empty(),
				List.of(PeaceOffer.Term.crowns(100)), 100L, NOW));
		var encoded = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE, encoded).getOrThrow();
		assertEquals(1, loaded.military.records.votes.size());
		Vote restored = loaded.military.records.votes.getFirst();
		assertEquals(opened.vote(), restored);
	}

	@Test
	void simulationNotifiesEveryMemberWhenVotePassesOrFails() {
		PlayerRef p1 = player(1);
		PlayerRef p2 = player(2);
		PlayerRef offline = player(3);
		Kingdom a = playerKingdom("Arden", p1, p2, offline);
		Kingdom b = scene.kingdom("Beren", 6);
		Kingdom c = scene.kingdom("Cairn", 6);
		Votes.Opened passedVote = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, b.id, Optional.empty(), List.of(), 0L, NOW));
		assertTrue(Votes.cast(state, passedVote.vote().id(), p2, Ballot.YES));
		Votes.Opened failedVote = assertInstanceOf(Votes.Opened.class,
			Votes.open(state, a.id, p1, Vote.Subject.WAR, c.id, Optional.empty(), List.of(), 0L, NOW));
		assertTrue(Votes.cast(state, failedVote.vote().id(), p2, Ballot.NO));
		assertTrue(Votes.cast(state, failedVote.vote().id(), offline, Ballot.NO));

		new Simulation(SimConfig.defaults()).advance(state, Simulation.STEP_TICKS);

		for (PlayerRef member : List.of(p1, p2, offline)) {
			List<NewsNotice> notices = NewsNotice.take(member, a.pendingNotices);
			assertEquals(2, notices.size());
			assertTrue(notices.stream().anyMatch(n -> n.event().equals("vote_war_passed")
				&& n.words().equals(List.of("Beren"))));
			assertTrue(notices.stream().anyMatch(n -> n.event().equals("vote_war_failed")
				&& n.words().equals(List.of("Cairn"))));
		}
		assertTrue(a.pendingNotices.isEmpty());
	}

	@Test
	void immediateVoteNotifiesMembers() {
		PlayerRef ruler = player(1);
		PlayerRef member = player(2);
		Kingdom a = playerKingdom("Arden", ruler, member);
		a.rulerDecidesAlone = true;
		Kingdom b = scene.kingdom("Beren", 6);
		Votes.OpenResult result = Votes.open(state, a.id, ruler, Vote.Subject.WAR, b.id,
			Optional.empty(), List.of(), 100L, NOW);
		assertInstanceOf(Votes.DecidedImmediately.class, result);

		for (PlayerRef player : List.of(ruler, member)) {
			List<NewsNotice> notices = NewsNotice.take(player, a.pendingNotices);
			assertEquals(1, notices.size());
			assertEquals("vote_war_passed", notices.getFirst().event());
			assertEquals(List.of("Beren"), notices.getFirst().words());
		}
	}

	private void endTheVote(PlayerRef voter) {
		Vote vote = state.military.records.votes.getFirst();
		Votes.cast(state, vote.id(), voter, Ballot.YES);
		Votes.step(state, vote.endsAt(), NOW);
	}

	@Test
	void aVoteForADemandTakesTheCrownsOfTheEnemy() {
		Kingdom a = playerKingdom("Arden", player(1), player(2));
		Kingdom b = scene.kingdom("Beren", 6);
		scene.capital(a).treasury.deposit(1000);
		scene.capital(b).treasury.deposit(1000);
		long own = scene.capital(a).treasury.balance();
		War war = Wars.declare(state, a, b, "test", 0L);
		war.score.put(a.id, 100);
		PeaceOffer demand = new PeaceOffer(war.id, a.id, b.id, b.id, List.of(PeaceOffer.Term.crowns(500)));
		assertInstanceOf(Votes.Opened.class, Votes.openPeace(state, demand, player(1), 100L, NOW));
		var encoded = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
		assertEquals(state.military.records.votes,
			StateCodecs.STATE.parse(JsonOps.INSTANCE, encoded).getOrThrow().military.records.votes);
		endTheVote(player(2));
		assertFalse(Wars.atWar(state, a.id, b.id));
		assertEquals(own + 500, scene.capital(a).treasury.balance());
	}

	@Test
	void aVoteDoesNotAcceptAnOfferWithOtherTerms() {
		Kingdom a = playerKingdom("Arden", player(1), player(2));
		Kingdom b = playerKingdom("Beren", player(3));
		scene.capital(a).treasury.deposit(1000);
		long own = scene.capital(a).treasury.balance();
		War war = Wars.declare(state, a, b, "test", 0L);
		PeaceOffer white = PeaceOffer.white(war.id, a.id, b.id);
		Votes.openPeace(state, white, player(1), 100L, NOW);
		state.military.records.offers.add(new PeaceOffer(war.id, b.id, a.id, a.id, List.of(PeaceOffer.Term.crowns(900))));
		endTheVote(player(2));
		assertTrue(Wars.atWar(state, a.id, b.id));
		assertEquals(own, scene.capital(a).treasury.balance());
		assertTrue(state.military.records.offers.contains(white));
	}

	@Test
	void aVoteForAReceivedOfferAcceptsIt() {
		Kingdom a = playerKingdom("Arden", player(1), player(2));
		Kingdom b = playerKingdom("Beren", player(3));
		scene.capital(b).treasury.deposit(1000);
		long own = scene.capital(a).treasury.balance();
		War war = Wars.declare(state, a, b, "test", 0L);
		state.military.records.offers.add(new PeaceOffer(war.id, b.id, a.id, b.id, List.of(PeaceOffer.Term.crowns(300))));
		Votes.open(state, a.id, player(1), Vote.Subject.PEACE, b.id, Optional.empty(), List.of(), 100L, NOW);
		endTheVote(player(2));
		assertFalse(Wars.atWar(state, a.id, b.id));
		assertEquals(own + 300, scene.capital(a).treasury.balance());
	}

	@Test
	void aVoteOfAnOldSaveOffersTheTermsItself() {
		Kingdom a = playerKingdom("Arden", player(1), player(2));
		Kingdom b = scene.kingdom("Beren", 6);
		Wars.declare(state, a, b, "test", 0L);
		Votes.open(state, a.id, player(1), Vote.Subject.PEACE, b.id, Optional.empty(),
			List.of(PeaceOffer.Term.crowns(100)), 100L, NOW);
		String saved = StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow().toString();
		String old = saved.replace("\"giver\":" + a.id + ",", "");
		assertTrue(old.length() < saved.length());
		CivWorldState loaded = StateCodecs.STATE.parse(JsonOps.INSTANCE, JsonParser.parseString(old)).getOrThrow();
		assertEquals(state.military.records.votes, loaded.military.records.votes);
	}
}
