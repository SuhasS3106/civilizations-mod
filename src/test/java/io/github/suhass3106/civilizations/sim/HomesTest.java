package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import org.junit.jupiter.api.Test;

class HomesTest {
	private static Village village() {
		return new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	}

	private static void house(Village v, int id, int beds) {
		v.buildings.add(new Building(id, Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), false, beds, 0));
	}

	private static Citizen citizen(Village v, int id) {
		Citizen c = new Citizen(id, "C" + id, false, false);
		v.citizens.add(c);
		return c;
	}

	@Test
	void fillsLowestIdHouseFirst() {
		Village v = village();
		house(v, 5, 3);
		house(v, 2, 3);
		for (int id = 1; id <= 4; id++) {
			citizen(v, id);
		}
		Homes.assign(v);
		assertEquals(2, v.citizens.get(0).homeBuildingId);
		assertEquals(2, v.citizens.get(1).homeBuildingId);
		assertEquals(2, v.citizens.get(2).homeBuildingId);
		assertEquals(5, v.citizens.get(3).homeBuildingId);
	}

	@Test
	void demolishedHomeIsReassigned() {
		Village v = village();
		house(v, 2, 1);
		Citizen c = citizen(v, 1);
		c.homeBuildingId = 9;
		Homes.assign(v);
		assertEquals(2, c.homeBuildingId);
	}

	@Test
	void overfullHomeMovesHighestIdsOut() {
		Village v = village();
		house(v, 2, 1);
		Citizen first = citizen(v, 1);
		Citizen second = citizen(v, 3);
		first.homeBuildingId = 2;
		second.homeBuildingId = 2;
		Homes.assign(v);
		assertEquals(2, first.homeBuildingId);
		assertNull(second.homeBuildingId);
	}

	@Test
	void deadCitizenLosesHome() {
		Village v = village();
		house(v, 2, 1);
		Citizen c = citizen(v, 1);
		c.homeBuildingId = 2;
		c.dead = true;
		Homes.assign(v);
		assertNull(c.homeBuildingId);
	}
}
