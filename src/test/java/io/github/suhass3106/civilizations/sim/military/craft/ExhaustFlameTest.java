package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExhaustFlameTest {
	@Test
	void flameGrowsWithTheSpeedAndTheThrottle() {
		ExhaustFlame idle = ExhaustFlame.of(true, 0, 0, false);
		ExhaustFlame throttled = ExhaustFlame.of(true, 1, 0, false);
		ExhaustFlame fast = ExhaustFlame.of(true, 1, 1, false);
		assertTrue(idle.length() < throttled.length() && throttled.length() < fast.length());
		assertTrue(idle.brightness() < throttled.brightness() && throttled.brightness() < fast.brightness());
	}

	@Test
	void boosterHasRingsAndTheLongestFlame() {
		ExhaustFlame full = ExhaustFlame.of(true, 1, 1, false);
		ExhaustFlame boosted = ExhaustFlame.of(true, 1, 0.5, true);
		assertEquals(0, full.rings());
		assertEquals(ExhaustFlame.MOST_RINGS, boosted.rings());
		assertTrue(boosted.length() > full.length());
		assertTrue(ExhaustFlame.of(true, 1, 1, true).length() > boosted.length());
	}

	@Test
	void parkedJetHasNoFlame() {
		assertFalse(ExhaustFlame.of(false, 1, 1, true).isVisible());
		ExhaustFlame flame = ExhaustFlame.of(true, 1, 1, false);
		for (int tick = 0; tick < 40; tick++) {
			flame = flame.towards(ExhaustFlame.NONE, 0.25);
		}
		assertFalse(flame.isVisible());
	}
}
