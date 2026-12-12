package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VillageEventsTest {
	@Test
	void raidDefendedAddsEvent() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		v.status = Village.Status.RULED;
		VillageEvents.raidDefended(v, SimConfig.defaults());
		assertEquals(15, v.approval.events().get("raid_defended").amount());
	}

	@Test
	void unclaimedVillageGetsNoEvent() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		VillageEvents.raidDefended(v, SimConfig.defaults());
		assertTrue(v.approval.events().isEmpty());
	}
}
