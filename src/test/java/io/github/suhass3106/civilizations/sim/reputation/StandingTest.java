package io.github.suhass3106.civilizations.sim.reputation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import org.junit.jupiter.api.Test;

class StandingTest {
	@Test
	void standingHasExactLimits() {
		KingdomSettings settings = KingdomSettings.defaults();
		assertEquals(Standing.FRIENDLY, Standing.of(100, settings));
		assertEquals(Standing.NEUTRAL, Standing.of(99, settings));
		assertEquals(Standing.NEUTRAL, Standing.of(-29, settings));
		assertEquals(Standing.WARNED, Standing.of(-30, settings));
		assertEquals(Standing.WARNED, Standing.of(-59, settings));
		assertEquals(Standing.HOSTILE, Standing.of(-60, settings));
	}
}
