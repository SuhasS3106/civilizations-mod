package io.github.suhass3106.civilizations.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RollingCountTest {
	@Test
	void theFirstValueShowsAtOnceWithNoChange() {
		RollingCount count = new RollingCount();
		count.set(340, 0);
		assertEquals(340, count.shown(0));
		assertEquals(0, count.change(0));
	}

	@Test
	void aNewValueRollsToItsTarget() {
		RollingCount count = new RollingCount();
		count.set(100, 0);
		count.set(200, 1000);
		assertEquals(100, count.shown(1000));
		long middle = count.shown(1000 + RollingCount.ROLL_MILLIS / 2);
		assertTrue(middle > 100 && middle < 200, "middle " + middle);
		assertEquals(200, count.shown(1000 + RollingCount.ROLL_MILLIS));
	}

	@Test
	void changesAddUpWhileTheyAreVisible() {
		RollingCount count = new RollingCount();
		count.set(100, 0);
		count.set(130, 1000);
		count.set(120, 1500);
		assertEquals(20, count.change(1500));
		assertEquals(0, count.change(1500 + RollingCount.CHANGE_MILLIS));
	}

	@Test
	void resetForgetsTheOldKingdom() {
		RollingCount count = new RollingCount();
		count.set(100, 0);
		count.reset();
		count.set(5, 10);
		assertEquals(5, count.shown(10));
		assertEquals(0, count.change(10));
	}

	@Test
	void largeAmountsAreShort() {
		assertEquals("12,345", Amounts.compact(12_345));
		assertEquals("123K", Amounts.compact(123_456));
		assertEquals("1.2M", Amounts.compact(1_299_999));
	}
}
