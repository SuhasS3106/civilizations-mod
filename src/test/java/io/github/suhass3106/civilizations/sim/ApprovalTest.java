package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ApprovalTest {
	private final SimConfig config = SimConfig.defaults();

	@Test
	void driftNeverOvershoots() {
		Approval a = new Approval();
		a.drift(50.02, config);
		assertEquals(50.02, a.value(), 1e-9);
	}

	@Test
	void driftMovesByStep() {
		Approval a = new Approval();
		a.drift(60, config);
		assertEquals(50.05, a.value(), 1e-9);
		a.drift(0, config);
		assertEquals(50.0, a.value(), 1e-9);
	}

	@Test
	void emptyVillageTargetIsFinite() {
		Village v = new Village(1, "Empty", new Pos(0, 64, 0), 1L);
		double target = v.approval.target(v, config);
		assertTrue(target >= 0 && target <= 100, "target " + target);
	}

	@Test
	void factorsAreRecorded() {
		Village v = new Village(1, "Empty", new Pos(0, 64, 0), 1L);
		v.approval.target(v, config);
		assertEquals(6, v.approval.factors().size());
	}

	@Test
	void highTaxesLowerTheTarget() {
		Village low = new Village(1, "Low", new Pos(0, 64, 0), 1L);
		low.taxRate = 0.5;
		Village high = low.copy();
		high.taxRate = 2.0;
		assertTrue(low.approval.target(low, config) > high.approval.target(high, config));
	}

	@Test
	void eventsDecayToNothing() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		double before = v.approval.target(v, config);
		v.approval.addEvent("demolition", -40, config);
		assertTrue(v.approval.target(v, config) < before);
		for (int day = 0; day < config.eventDecayDays(); day++) {
			v.approval.decayEvents();
		}
		assertEquals(before, v.approval.target(v, config), 1e-9);
	}
}
