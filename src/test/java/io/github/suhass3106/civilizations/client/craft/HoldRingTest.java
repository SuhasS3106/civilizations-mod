package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HoldRingTest {
	@Test
	void theRingIsFullAfterOneSecond() {
		assertEquals(0.5F, HoldRing.share(10), 1.0E-6F);
		assertEquals(1.0F, HoldRing.share(20), 1.0E-6F);
		assertEquals(1.0F, HoldRing.share(35), 1.0E-6F);
	}

	@Test
	void releasingTheButtonClearsTheRing() {
		assertEquals(0.0F, HoldRing.share(0), 1.0E-6F);
		assertEquals(0.0F, HoldRing.share(-5), 1.0E-6F);
	}

	@Test
	void noNoiseAboveHalfTheSignal() {
		assertEquals(0.0F, SignalNoise.strength(1.0), 1.0E-6F);
		assertEquals(0.0F, SignalNoise.strength(0.5), 1.0E-6F);
		assertEquals(0.5F, SignalNoise.strength(0.25), 1.0E-6F);
		assertEquals(1.0F, SignalNoise.strength(0.0), 1.0E-6F);
	}
}
