package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class StateEqualityTest {
	@Test
	void copyIsEqualButIndependent() {
		CivWorldState state = new CivWorldState();
		Village village = new Village(1, "Ashford", new Pos(0, 64, 0), 7L);
		village.citizens.add(new Citizen(1, "Alda", false, false));
		state.villages.add(village);

		CivWorldState copy = state.copy();
		assertEquals(state, copy);

		copy.villages.get(0).citizens.get(0).job = Job.BUILDER;
		assertNotEquals(state, copy);
		assertEquals(Job.IDLE, state.villages.get(0).citizens.get(0).job);
	}
}
