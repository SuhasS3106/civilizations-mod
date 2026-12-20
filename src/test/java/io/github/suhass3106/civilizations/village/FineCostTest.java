package io.github.suhass3106.civilizations.village;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import org.junit.jupiter.api.Test;

class FineCostTest {
	@Test
	void fineCostsTwoCoinsForEachPoint() {
		KingdomSettings settings = KingdomSettings.defaults();
		assertEquals(0L, Fine.cost(0, settings));
		assertEquals(0L, Fine.cost(25, settings));
		assertEquals(60L, Fine.cost(-30, settings));
		assertEquals(120L, Fine.cost(-60, settings));
	}
}
