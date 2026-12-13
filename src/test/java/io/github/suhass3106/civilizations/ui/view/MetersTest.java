package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.DayAccount;
import java.util.List;
import org.junit.jupiter.api.Test;

class MetersTest {
	private static DayAccount day(long taxes, long paid) {
		return new DayAccount(1, taxes, 0, 0, 0, paid, 0, 0);
	}

	@Test
	void percentIsCapped() {
		assertEquals(100, Meters.percent(30, 10));
		assertEquals(50, Meters.percent(5, 10));
		assertEquals(0, Meters.percent(-4, 10));
	}

	@Test
	void percentOfNothing() {
		assertEquals(0, Meters.percent(0, 0));
		assertEquals(100, Meters.percent(3, 0));
	}

	@Test
	void approvalTiers() {
		assertEquals(Meters.Tier.POSITIVE, Meters.approvalTier(80, 30));
		assertEquals(Meters.Tier.ACCENT, Meters.approvalTier(50, 30));
		assertEquals(Meters.Tier.NEGATIVE, Meters.approvalTier(30, 30));
	}

	@Test
	void ledgerBarsScaleToTheLargestDay() {
		int[] bars = Meters.ledgerBars(List.of(day(10, 0), day(0, 20), day(5, 0)), 40);
		assertArrayEquals(new int[] {20, -40, 10}, bars);
	}

	@Test
	void emptyLedgerHasNoBars() {
		assertEquals(0, Meters.ledgerBars(List.of(), 40).length);
		assertArrayEquals(new int[] {0}, Meters.ledgerBars(List.of(day(0, 0)), 40));
	}
}
