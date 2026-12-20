package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StaffingTest {
	private static final SimConfig CONFIG = SimConfig.defaults();

	private static Village village() {
		return new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	}

	private static Building addBuilding(Village v, String definitionId, Effects effects) {
		int id = v.newId();
		Building b = new Building(id, definitionId, 1, new Pos(id * 10, 64, 0), 0, Set.of(new Pos(id * 10, 64, 0)),
			effects.beds(), effects.jobSlots());
		v.buildings.add(b);
		v.buildingEffects.put(id, effects);
		return b;
	}

	private static Citizen addStaff(Village v) {
		Citizen c = new Citizen(v.newId(), "S" + v.citizens.size(), false, false);
		c.job = Job.STAFF;
		v.citizens.add(c);
		return c;
	}

	@Test
	void staffFillTheEmptiestBuildingFirst() {
		Village v = village();
		Building hall = addBuilding(v, Building.TOWN_HALL, new Effects(0, 0, 0, 80, true, 0, 2));
		Building warehouse = addBuilding(v, Building.WAREHOUSE, new Effects(0, 0, 0, 0, false, 1024, 4));
		Citizen c1 = addStaff(v);
		Citizen c2 = addStaff(v);
		Citizen c3 = addStaff(v);

		Staffing.assign(v);

		assertEquals(hall.id(), c1.workplaceId);
		assertEquals(warehouse.id(), c2.workplaceId);
		assertEquals(warehouse.id(), c3.workplaceId);
		assertEquals(1, Staffing.working(v, hall.id()));
		assertEquals(2, Staffing.working(v, warehouse.id()));
		assertEquals(0.5, Staffing.ratio(v, hall.id()));
		assertEquals(0.5, Staffing.ratio(v, warehouse.id()));
		assertEquals(6, Staffing.required(v));
	}

	@Test
	void handSelectedPlaceWins() {
		Village v = village();
		Building hall = addBuilding(v, Building.TOWN_HALL, new Effects(0, 0, 0, 80, true, 0, 2));
		Building storehouse = addBuilding(v, Building.STOREHOUSE, new Effects(0, 0, 0, 0, false, 512, 1));
		Citizen c1 = addStaff(v);
		Citizen c2 = addStaff(v);
		c1.workplaceOverride = storehouse.id();

		Staffing.assign(v);

		assertEquals(storehouse.id(), c1.workplaceId);
		assertEquals(hall.id(), c2.workplaceId);
	}

	@Test
	void demolishedBuildingFreesItsStaff() {
		Village v = village();
		Building hall = addBuilding(v, Building.TOWN_HALL, new Effects(0, 0, 0, 80, true, 0, 2));
		Citizen c1 = addStaff(v);
		c1.workplaceOverride = hall.id();
		Staffing.assign(v);
		assertEquals(hall.id(), c1.workplaceId);

		Simulation sim = new Simulation(CONFIG);
		v.constructionQueue.add(new ConstructionJob(v.newId(), ConstructionJob.Type.DEMOLISH, hall, Effects.NONE, List.of()));
		sim.finishJob(v, v.constructionQueue.get(0).id);

		assertNull(c1.workplaceId);
		assertNull(c1.workplaceOverride);
		assertEquals(0, Staffing.working(v, hall.id()));
		assertEquals(0, Staffing.required(v));
	}

	@Test
	void noStaffGivesZeroNotAnError() {
		Village v = village();
		Building house = addBuilding(v, Building.HOUSE, new Effects(3, 0, 0, 0, false, 0, 0));
		Building station = addBuilding(v, Building.TRAIN_STATION, new Effects(0, 0, 0, 0, false, 0, 2));
		v.jobTargets.put(Job.STAFF, 0);
		JobAssigner.assign(v);

		assertEquals(0, Staffing.working(v, station.id()));
		assertEquals(0.0, Staffing.ratio(v, station.id()));
		assertEquals(1.0, Staffing.ratio(v, house.id()));
	}

	@Test
	void beddingAndRadiusDoNotNeedStaff() {
		Village v = village();
		addBuilding(v, Building.HOUSE, new Effects(4, 0, 0, 0, false, 0, 0));
		Building hall = addBuilding(v, Building.TOWN_HALL, new Effects(0, 0, 0, 96, true, 0, 3));
		Building storehouse = addBuilding(v, Building.STOREHOUSE, new Effects(0, 0, 0, 0, false, 512, 1));
		Simulation.applyEffects(v, CONFIG);
		v.stockpile.add("minecraft:oak_log", 400);
		v.jobTargets.put(Job.STAFF, 0);
		JobAssigner.assign(v);

		assertEquals(0, Staffing.working(v, hall.id()));
		assertEquals(0, Staffing.working(v, storehouse.id()));
		assertEquals(4, DailyStep.freeBeds(v));
		assertEquals(96, v.buildRadius);
		assertEquals(400, v.stockpile.total());
	}
}
