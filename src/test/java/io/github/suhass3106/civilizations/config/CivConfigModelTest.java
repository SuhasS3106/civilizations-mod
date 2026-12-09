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
		assertEquals(-50, model.reputationAmount(ReputationEvent.KILL_VILLAGER));
	}
}
