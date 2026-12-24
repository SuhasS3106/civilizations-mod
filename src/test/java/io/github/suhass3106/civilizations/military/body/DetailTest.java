package io.github.suhass3106.civilizations.military.body;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DetailTest {
	@Test
	void distanceGivesTheLevel() {
		assertEquals(Detail.FULL, Detail.at(0));
		assertEquals(Detail.FULL, Detail.at(31.9));
		assertEquals(Detail.GROUP, Detail.at(32));
		assertEquals(Detail.GROUP, Detail.at(95.9));
		assertEquals(Detail.DISTANT, Detail.at(96));
		assertEquals(Detail.DISTANT, Detail.at(Double.POSITIVE_INFINITY));
	}

	@Test
	void soldierInContactDecidesAtTheSameIntervalAtAllDistances() {
		for (Detail detail : Detail.values()) {
			assertEquals(10, detail.decisionTicks(true));
		}
	}

	@Test
	void distantSoldierDecidesLessFrequently() {
		assertEquals(10, Detail.FULL.decisionTicks(false));
		assertEquals(20, Detail.GROUP.decisionTicks(false));
		assertEquals(40, Detail.DISTANT.decisionTicks(false));
	}
}
