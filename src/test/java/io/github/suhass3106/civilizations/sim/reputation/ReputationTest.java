package io.github.suhass3106.civilizations.sim.reputation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReputationTest {
	private final SimConfig config = SimConfig.defaults();
	private final KingdomSettings settings = KingdomSettings.defaults();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Kingdom kingdom() {
		return new Kingdom(1);
	}

	@Test
	void eventsChangeReputation() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, 2, 0);
		Reputation.apply(k, player, 5, 0);
		Reputation.apply(k, player, -10, 0);
		assertEquals(2 + 5 - 10, k.reputation.get(player));
	}

	@Test
	void heroIsEligibleImmediately() {
		Kingdom k = kingdom();
		assertFalse(Reputation.eligible(k, player, config));
		k.heroes.add(player);
		assertTrue(Reputation.eligible(k, player, config));
	}

	@Test
	void reputationThresholdMakesEligible() {
		Kingdom k = kingdom();
		k.reputation.put(player, 99);
		assertFalse(Reputation.eligible(k, player, config));
		Reputation.apply(k, player, 3, 0);
		assertTrue(Reputation.eligible(k, player, config));
	}

	@Test
	void noDecayInsideWindow() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, 50, 0);
		Reputation.decay(k, config.reputationDecayDays(), config);
		assertEquals(50, k.reputation.get(player));
	}

	@Test
	void decaysTowardNeutral() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, 50, 0);
		Reputation.decay(k, config.reputationDecayDays() + 1, config);
		assertEquals(40, k.reputation.get(player));
	}

	@Test
	void reputationRecoversAfterTenDays() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, -40, 0);
		Reputation.decay(k, 10, config);
		assertEquals(-40, k.reputation.get(player));
		Reputation.decay(k, 11, config);
		assertEquals(-30, k.reputation.get(player));
		Reputation.decay(k, 12, config);
		assertEquals(-20, k.reputation.get(player));
	}

	@Test
	void negativeDecaysUp() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, -15, 0);
		long day = config.reputationDecayDays() + 1;
		Reputation.decay(k, day, config);
		assertEquals(-5, k.reputation.get(player));
		Reputation.decay(k, day + 1, config);
		assertEquals(0, k.reputation.get(player));
		Reputation.decay(k, day + 2, config);
		assertEquals(0, k.reputation.get(player));
	}

	@Test
	void contactResetsWindow() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, 50, 0);
		Reputation.apply(k, player, 0, 8);
		Reputation.decay(k, 12, config);
		assertEquals(50, k.reputation.get(player));
	}

	@Test
	void missingContactStartsWindow() {
		Kingdom k = kingdom();
		k.reputation.put(player, 50);
		Reputation.decay(k, 100, config);
		assertEquals(50, k.reputation.get(player));
		assertEquals(100L, k.lastContact.get(player));
	}

	@Test
	void heroStaysEligible() {
		Kingdom k = kingdom();
		k.heroes.add(player);
		Reputation.apply(k, player, 5, 0);
		Reputation.decay(k, 100, config);
		Reputation.decay(k, 101, config);
		assertEquals(0, k.reputation.get(player));
		assertTrue(Reputation.eligible(k, player, config));
	}

	@Test
	void oneKillWarnsAndTwoMakeHostile() {
		Kingdom k = kingdom();
		Reputation.apply(k, player, -50, 0);
		assertEquals(Standing.WARNED, Standing.of(k.reputation.get(player), settings));
		Reputation.apply(k, player, -50, 0);
		assertEquals(Standing.HOSTILE, Standing.of(k.reputation.get(player), settings));
	}

	@Test
	void reputationIsSharedByAllSettlements() {
		CivWorldState state = new CivWorldState();
		Kingdom k = Kingdoms.create(state, "Arden", 0);
		Village a = new Village(1, "A", new Pos(0, 64, 0), 1L);
		Village b = new Village(2, "B", new Pos(500, 64, 0), 2L);
		state.villages.add(a);
		state.villages.add(b);
		Kingdoms.addVillage(state, k, a);
		Kingdoms.addVillage(state, k, b);
		Reputation.apply(k, player, 45, 0);
		assertEquals(45, Kingdoms.of(state, a.id).orElseThrow().reputation.get(player));
		assertEquals(45, Kingdoms.of(state, b.id).orElseThrow().reputation.get(player));
	}
}
