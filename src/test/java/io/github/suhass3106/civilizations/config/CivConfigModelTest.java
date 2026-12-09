package io.github.suhass3106.civilizations.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import org.junit.jupiter.api.Test;

class CivConfigModelTest {
	@Test
	void defaultsMatchSimConfigDefaults() {
		assertEquals(SimConfig.defaults(), new CivConfigModel().toSimConfig());
	}

	@Test
	void reputationAmountsMatchSpecStart() {
		CivConfigModel model = new CivConfigModel();
		assertEquals(2, model.reputationAmount(ReputationEvent.TRADE));
		assertEquals(5, model.reputationAmount(ReputationEvent.GOLEM_REPAIR));
		assertEquals(3, model.reputationAmount(ReputationEvent.SURFACE_MOB_KILL));
		assertEquals(-10, model.reputationAmount(ReputationEvent.HURT_VILLAGER));
		assertEquals(-50, model.reputationAmount(ReputationEvent.KILL_VILLAGER));
		assertEquals(-30, model.reputationAmount(ReputationEvent.KILL_GOLEM));
		assertEquals(-5, model.reputationAmount(ReputationEvent.TAKE_FROM_CONTAINER));
	}

	@Test
	void everyEventReadsItsOwnValue() {
		ReputationAmounts amounts = new ReputationAmounts(1, 2, 3, 4, 5, 6, 7);
		assertEquals(1, amounts.amount(ReputationEvent.TRADE));
		assertEquals(2, amounts.amount(ReputationEvent.GOLEM_REPAIR));
		assertEquals(3, amounts.amount(ReputationEvent.SURFACE_MOB_KILL));
		assertEquals(4, amounts.amount(ReputationEvent.HURT_VILLAGER));
		assertEquals(5, amounts.amount(ReputationEvent.KILL_VILLAGER));
		assertEquals(6, amounts.amount(ReputationEvent.KILL_GOLEM));
		assertEquals(7, amounts.amount(ReputationEvent.TAKE_FROM_CONTAINER));
	}
}
