package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RevoltTest {
	private static final Pos CENTRE = new Pos(0, 64, 0);
	private static final PlayerRef RULER = new PlayerRef(new UUID(0, 1));

	private static Kingdom ruled(CivWorldState state, double approval) {
		Village v = new Village(1, "Town", CENTRE, 1);
		v.approval.set(approval);
		v.citizens.add(new Citizen(10, "a", false, false));
		state.villages.add(v);
		Kingdom k = new Kingdom(1);
		k.rulers.add(RULER);
		k.villageIds.add(1);
		k.capitalId = 1;
		state.kingdoms.add(k);
		return k;
	}

	private static void days(CivWorldState state, Kingdom k, int count) {
		for (int i = 0; i < count; i++) {
			Revolt.daily(state, k);
		}
	}

	@Test
	void fifthDayRemovesTheCrown() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		days(state, k, 4);
		assertTrue(k.playerRuled());
		Optional<PlayerRef> lost = Revolt.daily(state, k);
		assertEquals(RULER, lost.orElseThrow());
		assertFalse(k.playerRuled());
	}

	@Test
	void oneGoodDayStartsAgain() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		days(state, k, 4);
		state.villages.get(0).approval.set(50);
		Revolt.daily(state, k);
		assertEquals(0, k.unrestDays);
		state.villages.get(0).approval.set(0);
		days(state, k, 4);
		assertTrue(k.playerRuled());
	}

	@Test
	void exactlyFifteenIsSafe() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, Revolt.SAFE_APPROVAL);
		days(state, k, 10);
		assertTrue(k.playerRuled());
		assertEquals(0, k.unrestDays);
	}

	@Test
	void largeSettlementCountsMore() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		Village big = state.villages.get(0);
		for (int i = 0; i < 9; i++) {
			big.citizens.add(new Citizen(20 + i, "b" + i, false, false));
		}
		Village small = new Village(2, "Small", CENTRE, 2);
		small.approval.set(100);
		small.citizens.add(new Citizen(40, "s", false, false));
		state.villages.add(small);
		k.villageIds.add(2);
		assertTrue(Revolt.meanApproval(state, k) < Revolt.SAFE_APPROVAL);
	}

	@Test
	void exileCanRuleAnotherKingdom() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		days(state, k, 5);
		assertTrue(k.exiles.contains(RULER));
		assertEquals(Revolt.EXILE_REPUTATION, k.reputation.get(RULER));
		Kingdom other = Kingdoms.create(state, "Other", 0);
		other.rulers.add(RULER);
		assertEquals(Optional.of(other), Kingdoms.ruledBy(state, RULER));
	}

	@Test
	void npcKingdomDoesNotRevolt() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		k.rulers.clear();
		days(state, k, 10);
		assertEquals(0, k.unrestDays);
	}

	@Test
	void offlineRulerGetsTheWarnings() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		days(state, k, 5);
		assertEquals(1, k.pendingNotices.size());
		assertEquals(Revolt.CROWN_LOST_NOTICE, k.pendingNotices.get(0));
	}

	@Test
	void deadCitizensDoNotWeightApprovalAndEmptyRulersDoNotThrow() {
		CivWorldState state = new CivWorldState();
		Kingdom k = ruled(state, 0);
		Village town = state.villages.get(0);
		for (int i = 0; i < 9; i++) {
			Citizen dead = new Citizen(100 + i, "d" + i, false, false);
			dead.dead = true;
			town.citizens.add(dead);
		}
		Village happy = new Village(2, "Happy", CENTRE, 2);
		happy.approval.set(100);
		happy.citizens.add(new Citizen(40, "h", false, false));
		state.villages.add(happy);
		k.villageIds.add(2);
		assertEquals(50.0, Revolt.meanApproval(state, k), 1e-6);

		k.rulers.clear();
		assertEquals(null, Revolt.overthrow(state, k));
	}
}
