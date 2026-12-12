package io.github.suhass3106.civilizations.sim.reputation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReputationTest {
	private final SimConfig config = SimConfig.defaults();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Village village() {
		return new Village(1, "Ashford", new Pos(0, 65, 0), 1L);
	}

	@Test
	void eventsChangeReputation() {
		Village v = village();
		Reputation.apply(v, player, 2, 0);
		Reputation.apply(v, player, 5, 0);
		Reputation.apply(v, player, -10, 0);
		assertEquals(2 + 5 - 10, v.reputation.get(player));
	}

	@Test
	void heroIsEligibleImmediately() {
		Village v = village();
		assertFalse(Reputation.eligible(v, player, config));
		v.heroes.add(player);
		assertTrue(Reputation.eligible(v, player, config));
	}

	@Test
	void reputationThresholdMakesEligible() {
		Village v = village();
		v.reputation.put(player, 99);
		assertFalse(Reputation.eligible(v, player, config));
		Reputation.apply(v, player, 3, 0);
		assertTrue(Reputation.eligible(v, player, config));
	}

	@Test
	void noDecayInsideWindow() {
		Village v = village();
		Reputation.apply(v, player, 50, 0);
		Reputation.decay(v, config.reputationDecayDays(), config);
		assertEquals(50, v.reputation.get(player));
	}

	@Test
	void decaysTowardNeutral() {
		Village v = village();
		Reputation.apply(v, player, 50, 0);
		Reputation.decay(v, config.reputationDecayDays() + 1, config);
		assertEquals(40, v.reputation.get(player));
	}

	@Test
	void negativeDecaysUp() {
		Village v = village();
		Reputation.apply(v, player, -15, 0);
		long day = config.reputationDecayDays() + 1;
		Reputation.decay(v, day, config);
		assertEquals(-5, v.reputation.get(player));
		Reputation.decay(v, day + 1, config);
		assertEquals(0, v.reputation.get(player));
		Reputation.decay(v, day + 2, config);
		assertEquals(0, v.reputation.get(player));
	}

	@Test
	void contactResetsWindow() {
		Village v = village();
		Reputation.apply(v, player, 50, 0);
		Reputation.apply(v, player, 0, 8);
		Reputation.decay(v, 12, config);
		assertEquals(50, v.reputation.get(player));
	}

	@Test
	void missingContactStartsWindow() {
		Village v = village();
		v.reputation.put(player, 50);
		Reputation.decay(v, 100, config);
		assertEquals(50, v.reputation.get(player));
		assertEquals(100L, v.lastContact.get(player));
	}

	@Test
	void heroStaysEligible() {
		Village v = village();
		v.heroes.add(player);
		Reputation.apply(v, player, 5, 0);
		Reputation.decay(v, 100, config);
		Reputation.decay(v, 101, config);
		assertEquals(0, v.reputation.get(player));
		assertTrue(Reputation.eligible(v, player, config));
	}
}
