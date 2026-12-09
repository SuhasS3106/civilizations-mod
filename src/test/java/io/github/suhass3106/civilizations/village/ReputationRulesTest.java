package io.github.suhass3106.civilizations.village;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReputationRulesTest {
	@Test
	void surfaceIsWithinThreeBlocks() {
		assertTrue(ReputationRules.isSurface(64, 64));
		assertTrue(ReputationRules.isSurface(61, 64));
		assertFalse(ReputationRules.isSurface(60, 64));
	}
}
