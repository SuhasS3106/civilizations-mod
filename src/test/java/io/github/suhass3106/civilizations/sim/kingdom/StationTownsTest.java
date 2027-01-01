package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns.Stage;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StationTownsTest {
	private static final int STATION = 3;

	private static Village parent() {
		Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		parent.treasury.deposit(1000);
		return parent;
	}

	private static Village outpost(int id, Pos centre, boolean station) {
		Village outpost = new Village(id, "Outpost", centre, 9L);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = 1;
		outpost.resource = Resource.ORE;
		outpost.districtKey = "r:0:0:1";
		outpost.goodsMovedThisWeek = 10;
		if (station) {
			outpost.buildings.add(new Building(STATION, Building.TRAIN_STATION, 1, centre, 0, Set.of(), 0, 2));
			outpost.buildingEffects.put(STATION,
				new Effects(0, 2, 0, 0, false, 0, 0).with(Works.NONE, Set.of(Stop.PASSENGERS, Stop.GOODS)));
		}
		return outpost;
	}

	private static CivWorldState world(Village... villages) {
		CivWorldState state = new CivWorldState();
		for (Village v : villages) {
			state.villages.add(v);
		}
		return state;
	}

	private static void people(Village v, int count) {
		for (int i = 0; i < count; i++) {
			v.citizens.add(new Citizen(v.newId(), "C", false, false));
		}
	}

	@Test
	void roadOnlyStaysAnOutpost() {
		Village parent = parent();
		Village outpost = outpost(2, new Pos(500, 64, 0), false);
		CivWorldState state = world(parent, outpost);
		StationTowns.daily(state, outpost, 1);
		assertEquals(Stage.OUTPOST, outpost.stage);
	}

	@Test
	void stationWithGoodsStartsAHamlet() {
		Village parent = parent();
		Village outpost = outpost(2, new Pos(400, 64, 0), true);
		CivWorldState state = world(parent, outpost);
		StationTowns.daily(state, outpost, 1);
		assertEquals(Stage.HAMLET, outpost.stage);
	}

	@Test
	void nearStationStartsNoTown() {
		Village parent = parent();
		Village near = outpost(2, new Pos(399, 64, 0), true);
		CivWorldState state = world(parent, near);
		StationTowns.daily(state, near, 1);
		assertEquals(Stage.OUTPOST, near.stage);
	}

	@Test
	void busyStationGrowsFaster() {
		assertEquals(1, StationTowns.growthPoints(0, 0));
		assertEquals(2, StationTowns.growthPoints(0, 200));
		assertEquals(3, StationTowns.growthPoints(8, 0));
		assertEquals(4, StationTowns.growthPoints(40, 2000));
	}

	@Test
	void thePointsWaitForOneHouse() {
		Village hamlet = outpost(2, new Pos(500, 64, 0), true);
		hamlet.stage = Stage.HAMLET;
		CivWorldState state = world(parent(), hamlet);
		StationTowns.daily(state, hamlet, 1);
		assertEquals(1, hamlet.growthPoints);
		for (long day = 2; day <= 6; day++) {
			hamlet.goodsMovedThisWeek = 2000;
			StationTowns.daily(state, hamlet, day);
		}
		assertEquals(StationTowns.HOUSE_POINTS, hamlet.growthPoints);
	}

	@Test
	void fifteenCitizensMakeATown() {
		Village parent = parent();
		Village hamlet = outpost(2, new Pos(500, 64, 0), true);
		hamlet.stage = Stage.HAMLET;
		people(hamlet, 15);
		CivWorldState state = world(parent, hamlet);
		StationTowns.daily(state, hamlet, 1);
		assertEquals(Stage.TOWN, hamlet.stage);
		assertEquals(VillageKind.SETTLEMENT, hamlet.kind);
		assertEquals(null, hamlet.parentId);
		assertEquals("Ironridge", hamlet.name);
	}

	@Test
	void townKeepsTheLand() {
		Village parent = parent();
		Village hamlet = outpost(2, new Pos(500, 64, 0), true);
		hamlet.stage = Stage.HAMLET;
		people(hamlet, 15);
		CivWorldState state = world(parent, hamlet);
		StationTowns.daily(state, hamlet, 1);
		assertEquals("r:0:0:1", hamlet.districtKey);
	}

	@Test
	void noJobsMakePeopleLeave() {
		Village parent = parent();
		Village hamlet = outpost(2, new Pos(500, 64, 0), false);
		hamlet.stage = Stage.HAMLET;
		hamlet.goodsMovedThisWeek = 0;
		people(hamlet, 3);
		CivWorldState state = world(parent, hamlet);
		for (long day = 1; day <= 14; day++) {
			StationTowns.daily(state, hamlet, day);
		}
		assertEquals(2, hamlet.citizens.size());
		assertEquals(1, parent.citizens.size());
		for (long day = 15; day <= 16; day++) {
			StationTowns.daily(state, hamlet, day);
		}
		assertEquals(1, hamlet.citizens.size());
	}

	@Test
	void freeJobsCountsWorkplaceIdAndIgnoresDeadCitizens() {
		Village outpost = outpost(2, new Pos(500, 64, 0), true);
		Citizen staffed = new Citizen(outpost.newId(), "Staff", false, false);
		staffed.workplaceId = STATION;
		outpost.citizens.add(staffed);

		Citizen dead = new Citizen(outpost.newId(), "Dead", false, false);
		dead.dead = true;
		dead.workplaceId = STATION;
		dead.workplaceOverride = STATION;
		outpost.citizens.add(dead);

		assertEquals(1, StationTowns.freeJobs(outpost));
	}
}
