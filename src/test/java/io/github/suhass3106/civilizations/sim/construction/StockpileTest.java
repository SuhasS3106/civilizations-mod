package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StockpileTest {
	@Test
	void stockpileOverflowIsDiscarded() {
		Stockpile s = new Stockpile(10);
		assertEquals(5, s.add("minecraft:oak_log", 15));
		assertEquals(10L, s.counts().get("minecraft:oak_log"));
	}

	@Test
	void capacityIsSharedAcrossItems() {
		Stockpile s = new Stockpile(10);
		s.add("minecraft:dirt", 7);
		assertEquals(2, s.add("minecraft:oak_log", 5));
		assertEquals(10, s.total());
	}

	@Test
	void raisingCapacityAllowsMore() {
		Stockpile s = new Stockpile(1);
		s.setCapacity(3);
		assertEquals(0, s.add("minecraft:dirt", 3));
		assertEquals(3, s.capacity());
	}

	@Test
	void negativeAddsAreIgnored() {
		Stockpile s = new Stockpile(10);
		assertEquals(0, s.add("minecraft:dirt", -4));
		assertEquals(0, s.total());
	}
}
