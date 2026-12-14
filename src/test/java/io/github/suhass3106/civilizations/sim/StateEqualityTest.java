package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.suhass3106.civilizations.sim.rail.RailNetworkTest;
import org.junit.jupiter.api.Test;

class StateEqualityTest {
	@Test
	void copyIsEqualButIndependent() {
		CivWorldState state = new CivWorldState();
		Village village = new Village(1, "Ashford", new Pos(0, 64, 0), 7L);
		village.citizens.add(new Citizen(1, "Alda", false, false));
		village.scaffolding.add(new Pos(2, 65, 3));
		state.villages.add(village);

		CivWorldState copy = state.copy();
		assertEquals(state, copy);

		copy.villages.get(0).scaffolding.add(new Pos(2, 66, 3));
		assertNotEquals(state, copy);
		assertEquals(1, state.villages.get(0).scaffolding.size());

		copy.villages.get(0).scaffolding.remove(new Pos(2, 66, 3));
		assertEquals(state, copy);

		copy.villages.get(0).citizens.get(0).job = Job.BUILDER;
		assertNotEquals(state, copy);
		assertEquals(Job.IDLE, state.villages.get(0).citizens.get(0).job);
	}

	@Test
	void railNetworkIsPartOfTheState() {
		CivWorldState state = new CivWorldState();
		state.rail.nodes.addAll(RailNetworkTest.sample().nodes);
		state.rail.edges.add(RailNetworkTest.sample().edges.get(0));
		assertEquals(state, state.copy());

		CivWorldState other = state.copy();
		other.rail.nextId = 50;
		assertNotEquals(state, other);
	}
}
