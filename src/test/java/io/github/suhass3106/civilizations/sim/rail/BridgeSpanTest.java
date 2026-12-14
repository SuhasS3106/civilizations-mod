package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BridgeSpanTest {
	@Test
	void containsIsHalfOpen() {
		BridgeSpan span = new BridgeSpan(10, 50, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER);
		assertTrue(span.contains(10));
		assertFalse(span.contains(50));
		assertEquals(40, span.length(), 1e-9);
	}
}
