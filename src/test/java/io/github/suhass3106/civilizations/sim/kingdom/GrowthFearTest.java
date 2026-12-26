package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarDifficulty;
import org.junit.jupiter.api.Test;

class GrowthFearTest {
	private final CivWorldState state = new CivWorldState();

	private Kingdom kingdom(String name, int x, int settlements) {
		Kingdom k = Kingdoms.create(state, name, 0xFFFFFF);
		for (int i = 0; i < settlements; i++) {
			int id = state.villages.size() + 1;
			Village v = new Village(id, name + i, new Pos(x + i * 20, 64, 0), id);
			state.villages.add(v);
			Kingdoms.addVillage(state, k, v);
		}
		return k;
	}

	@Test
	void neighboursOfALargeKingdomLikeItLess() {
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom neighbour = kingdom("Near", 1000, 1);
		assertTrue(GrowthFear.growsQuickly(state, large));
		assertEquals(-10, GrowthFear.change(state, neighbour, large));
	}

	@Test
	void twoNeighboursMoveNearerToEachOther() {
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom first = kingdom("First", 800, 1);
		Kingdom second = kingdom("Second", -800, 1);
		assertTrue(GrowthFear.growsQuickly(state, large));
		assertEquals(10, GrowthFear.change(state, first, second));
		assertEquals(10, GrowthFear.change(state, second, first));
	}

	@Test
	void farKingdomDoesNotCare() {
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom far = kingdom("Far", (int) GrowthFear.RANGE + 100, 1);
		assertEquals(0, GrowthFear.change(state, far, large));
	}

	@Test
	void allyDoesNotFear() {
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom ally = kingdom("Ally", 500, 1);
		large.relations.put(ally.id, Relations.ALLIANCE_AT);
		ally.relations.put(large.id, Relations.ALLIANCE_AT);
		assertEquals(0, GrowthFear.change(state, ally, large));
	}

	@Test
	void easyWorldHasNoFear() {
		WarDifficulty.EASY.set(state);
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom near = kingdom("Near", 500, 1);
		assertEquals(0, GrowthFear.change(state, near, large));
	}

	@Test
	void hardWorldHasMoreFear() {
		WarDifficulty.HARD.set(state);
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom near = kingdom("Near", 500, 1);
		assertEquals(-20, GrowthFear.change(state, near, large));
	}

	@Test
	void threeSettlementsAreNotLarge() {
		Kingdom three = kingdom("Three", 0, 3);
		kingdom("Small", 500, 1);
		assertFalse(GrowthFear.growsQuickly(state, three));
	}

	@Test
	void onlyKingdomCausesNoError() {
		Kingdom alone = kingdom("Alone", 0, 5);
		assertFalse(GrowthFear.growsQuickly(state, alone));
		assertEquals(0, GrowthFear.change(state, alone, alone));
	}

	@Test
	void fearGoesAway() {
		Kingdom large = kingdom("Large", 0, 4);
		Kingdom near = kingdom("Near", 500, 1);
		large.personality = Personality.DEFENSIVE;
		near.personality = Personality.DEFENSIVE;
		for (int i = 0; i < 5; i++) {
			Relations.daily(state, Relations.Borders.none());
		}
		int duringGrowth = near.relations.get(large.id);
		assertEquals(0, duringGrowth);
		Kingdom third = kingdom("Other", 3000, 4);
		assertFalse(GrowthFear.growsQuickly(state, large));
		for (int i = 0; i < 5; i++) {
			Relations.daily(state, Relations.Borders.none());
		}
		assertTrue(near.relations.get(large.id) > duringGrowth);
		assertFalse(GrowthFear.growsQuickly(state, third));
	}
}
