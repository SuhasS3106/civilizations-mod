package io.github.suhass3106.civilizations.sim.military.gun;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BulletTotalsTest {
	private final BulletTotals totals = new BulletTotals();

	@Test
	void twoHitsInTenTicksGiveTheTotal() {
		assertEquals(3, totals.add(1, 3, 100));
		assertEquals(6, totals.add(1, 3, 109));
	}

	@Test
	void totalStartsAgainAfterTenTicks() {
		totals.add(1, 3, 100);
		totals.add(1, 3, 109);
		assertEquals(3, totals.add(1, 3, 110));
	}

	@Test
	void targetsHaveTheirOwnTotals() {
		totals.add(1, 3, 100);
		assertEquals(4, totals.add(2, 4, 100));
	}
}
