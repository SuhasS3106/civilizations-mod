package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReachTest {
	@Test
	void sixAgainstThreeGivesTwoForEachEnemy() {
		assertEquals(6, Reach.fighters(6, 3, Reach.NO_LIMIT, 20));
		assertEquals(6, Reach.fighters(9, 3, Reach.NO_LIMIT, 20));
		assertEquals(3, Reach.fighters(3, 6, Reach.NO_LIMIT, 20));
	}

	@Test
	void gateOfFiveBlocksLimitsTheFront() {
		assertEquals(5, Reach.fighters(60, 40, 5, 20));
		assertEquals(4, Reach.fighters(4, 40, 5, 20));
	}

	@Test
	void fastWeaponsStillReach() {
		assertEquals(1, Reach.forEachEnemy(5));
	}
}
