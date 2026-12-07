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
		Reputation.apply(v, player, ReputationEvent.TRADE);
		Reputation.apply(v, player, ReputationEvent.GOLEM_REPAIR);
		Reputation.apply(v, player, ReputationEvent.HURT_VILLAGER);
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
		Reputation.apply(v, player, ReputationEvent.SURFACE_MOB_KILL);
		assertTrue(Reputation.eligible(v, player, config));
	}

	@Test
	void decayMovesTowardNeutral() {
		Village v = village();
		v.reputation.put(player, 5);
		Reputation.decay(v, player, config.reputationDecayDays(), config);
		assertEquals(5, v.reputation.get(player));
		Reputation.decay(v, player, config.reputationDecayDays() + 1, config);
		assertEquals(4, v.reputation.get(player));

		v.reputation.put(player, -2);
		Reputation.decay(v, player, 30, config);
		assertEquals(-1, v.reputation.get(player));
	}

	@Test
	void decayStopsAtZero() {
		Village v = village();
		v.reputation.put(player, 0);
		Reputation.decay(v, player, 30, config);
		assertEquals(0, v.reputation.get(player));
	}
}
