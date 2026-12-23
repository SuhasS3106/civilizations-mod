package io.github.suhass3106.civilizations.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SlidingTopTest {
	@Test
	void startsAtItsTarget() {
		assertEquals(6, new SlidingTop().towards(6, 1000));
	}

	@Test
	void slidesDownAndComesBack() {
		SlidingTop top = new SlidingTop();
		top.towards(6, 0);
		int first = top.towards(38, 16);
		assertTrue(first > 6 && first < 38, "first " + first);
		long now = 16;
		for (int i = 0; i < 60; i++) {
			now += 16;
			top.towards(38, now);
		}
		assertEquals(38, top.towards(38, now));
		assertEquals(6, top.towards(6, now + SlidingTop.SETTLE_MILLIS));
	}
}
