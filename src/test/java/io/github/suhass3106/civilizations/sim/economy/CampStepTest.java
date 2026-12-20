package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CampStepTest {
	private static final int CAMP = 5;

	private static Village outpost(Resource resource) {
		Village v = new Village(2, "Outpost", new Pos(500, 64, 0), 7L);
		v.kind = VillageKind.OUTPOST;
		v.resource = resource;
		v.stockpile.setCapacity(256);
		v.buildings.add(new Building(CAMP, "civilizations:lumber_camp", 1, new Pos(505, 64, 5), 0, Set.of(), 0, 4));
		v.buildingEffects.put(CAMP, new Effects(0, 4, 0, 0, false, 0, 0, "civilizations:wood", 40));
		v.buildings.add(new Building(9, "civilizations:house", 1, new Pos(510, 64, 5), 0, Set.of(), 10, 0));
		return v;
	}

	private static void workers(Village v, int count) {
		for (int i = 0; i < count; i++) {
			Citizen c = new Citizen(v.newId(), "W", false, false);
			c.job = Job.CAMP_WORKER;
			c.workplaceOverride = CAMP;
			v.citizens.add(c);
		}
	}

	private static long wood(Village v) {
		return v.stockpile.count(Goods.WOOD);
	}

	@Test
	void fullCampMakesFortyWood() {
		Village v = outpost(Resource.WOOD);
		workers(v, 4);
		CampStep.run(v);
		assertEquals(40, wood(v));
	}

	@Test
	void halfTheWorkersMakeHalf() {
		Village v = outpost(Resource.WOOD);
		workers(v, 2);
		CampStep.run(v);
		assertEquals(20, wood(v));
	}

	@Test
	void jungleMakesMore() {
		Village v = outpost(Resource.RICH_WOOD);
		workers(v, 4);
		CampStep.run(v);
		assertEquals(60, wood(v));
	}

	@Test
	void wrongLandIsRefused() {
		Village v = outpost(Resource.ORE);
		workers(v, 4);
		CampStep.run(v);
		assertEquals(0, wood(v));
	}

	@Test
	void fullStoreStopsProduction() {
		Village v = outpost(Resource.WOOD);
		v.stockpile.setCapacity(40);
		v.stockpile.add(Goods.ORE, 40);
		workers(v, 4);
		CampStep.run(v);
		assertEquals(0, wood(v));
	}

	@Test
	void idlePeopleOfTheParentMoveIn() {
		Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		for (int i = 0; i < 6; i++) {
			parent.citizens.add(new Citizen(parent.newId(), "I", false, false));
		}
		Village v = outpost(Resource.WOOD);
		CampStep.recruit(parent, v);
		assertEquals(4, v.citizens.stream().filter(c -> c.job == Job.CAMP_WORKER || c.jobOverride == Job.CAMP_WORKER).count());
		assertEquals(2, parent.citizens.size());
	}

	@Test
	void recruitReallocatesUniqueIdsAndClearsRailEdge() {
		Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		for (int i = 0; i < 4; i++) {
			Citizen c = new Citizen(parent.newId(), "I" + i, false, false);
			c.railEdgeId = 99;
			parent.citizens.add(c);
		}
		Village outpost = outpost(Resource.WOOD);
		outpost.citizens.add(new Citizen(outpost.newId(), "Existing", false, false));

		CampStep.recruit(parent, outpost);

		Set<Integer> ids = new HashSet<>();
		for (Citizen c : outpost.citizens) {
			assertTrue(ids.add(c.id));
			assertNull(c.railEdgeId);
		}
		assertTrue(ids.add(outpost.newId()));
	}
}
