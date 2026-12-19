package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CitizenArrivalTest {
	@Test
	void traderArrivalKeepsTraderJob() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		Citizen trader = new Citizen(7, "Tom", false, false);
		trader.job = Job.TRADER;
		trader.profession = "minecraft:mason";
		CitizenArrival.admit(v, trader);
		assertEquals(Job.TRADER, trader.job);
		assertEquals(1, v.jobTargets.get(Job.TRADER));
		assertEquals("Tom joined", v.chronicle.getLast());
		assertTrue(v.nextId > 7);
	}
}
