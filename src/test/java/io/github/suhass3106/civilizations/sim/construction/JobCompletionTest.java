package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobCompletionTest {
	private static CivWorldState world(ConstructionJob job) {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		Citizen builder = new Citizen(v.newId(), "B", false, false);
		builder.jobOverride = Job.BUILDER;
		builder.job = Job.BUILDER;
		v.citizens.add(builder);
		v.constructionQueue.add(job);
		s.villages.add(v);
		return s;
	}

	private static List<WorkItem> items(int n) {
		List<WorkItem> list = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			list.add(new WorkItem(WorkKind.PLACE, new Pos(i, 65, 0), "minecraft:stone", 1));
		}
		return list;
	}

	@Test
	void finishedBuildIsRegisteredWithEffects() {
		Building hall = new Building(5, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		ConstructionJob job = new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, new Effects(0, 0, 0, 80, true, 0), items(3));
		CivWorldState s = world(job);
		new Simulation(SimConfig.defaults()).advance(s, 20 * 20);
		Village v = s.villages.get(0);
		assertEquals(List.of(hall), v.buildings);
		assertTrue(v.constructionQueue.isEmpty());
		assertEquals(80, v.buildRadius);
		assertTrue(v.chronicle.contains(Building.TOWN_HALL + " finished"));
	}

	@Test
	void upgradeKeepsOldLevelUntilDone() {
		Building level1 = new Building(5, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		Building level2 = new Building(5, Building.TOWN_HALL, 2, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		ConstructionJob job = new ConstructionJob(1, ConstructionJob.Type.UPGRADE, level2, new Effects(0, 0, 0, 64, false, 0), items(500));
		CivWorldState s = world(job);
		Village v = s.villages.get(0);
		v.buildings.add(level1);
		v.buildRadius = 80;
		new Simulation(SimConfig.defaults()).advance(s, 40);
		assertEquals(List.of(level1), v.buildings);
		assertEquals(80, v.buildRadius);
		new Simulation(SimConfig.defaults()).advance(s, 24000 * 3);
		assertEquals(List.of(level2), v.buildings);
		assertEquals(64, v.buildRadius);
	}

	@Test
	void demolitionRemovesTheBuilding() {
		Building house = new Building(5, Building.HOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 2, 0);
		ConstructionJob job = new ConstructionJob(1, ConstructionJob.Type.DEMOLISH, house, Effects.NONE, items(2));
		CivWorldState s = world(job);
		s.villages.get(0).buildings.add(house);
		new Simulation(SimConfig.defaults()).advance(s, 20 * 10);
		assertTrue(s.villages.get(0).buildings.isEmpty());
	}

	@Test
	void aWatchedSiteWaitsForItsBuilders() {
		Building hall = new Building(5, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, Effects.NONE, items(200)));
		Village v = s.villages.get(0);
		new Simulation(SimConfig.defaults()).advance(s, 20 * 150, village -> true);
		assertEquals(Simulation.WATCHED_BACKLOG, v.backlog.size());
		assertEquals(Simulation.WATCHED_BACKLOG, v.constructionQueue.get(0).nextIndex());
	}

	@Test
	void aWatchedBuildingIsFinishedAfterItsLastBlock() {
		Building hall = new Building(5, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, Effects.NONE, items(3)));
		Village v = s.villages.get(0);
		Simulation simulation = new Simulation(SimConfig.defaults());
		simulation.advance(s, 20 * 20, village -> true);
		assertEquals(3, v.backlog.size());
		assertTrue(v.buildings.isEmpty());
		v.backlog.clear();
		simulation.advance(s, 20 * 21, village -> true);
		assertEquals(List.of(hall), v.buildings);
		assertTrue(v.constructionQueue.isEmpty());
	}

	@Test
	void finishedJobItemsWaitInBacklog() {
		Building hall = new Building(5, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		List<WorkItem> work = items(3);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, Effects.NONE, work));
		new Simulation(SimConfig.defaults()).advance(s, 20 * 20);
		assertEquals(work, s.villages.get(0).backlog);
	}

	@Test
	void rebuildingWarehouseDoesNotStackCapacity() {
		Simulation sim = new Simulation(SimConfig.defaults());
		Building store = new Building(5, Building.WAREHOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		Effects storage = new Effects(0, 0, 0, 0, false, 512);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, store, storage, items(1)));
		Village v = s.villages.get(0);
		sim.advance(s, 100);
		v.constructionQueue.add(new ConstructionJob(2, ConstructionJob.Type.DEMOLISH, store, Effects.NONE, items(1)));
		sim.advance(s, 200);
		assertEquals(256, v.stockpile.capacity());
		v.constructionQueue.add(new ConstructionJob(3, ConstructionJob.Type.BUILD, store, storage, items(1)));
		sim.advance(s, 300);
		assertEquals(256 + 512, v.stockpile.capacity());
	}

	@Test
	void upgradeReplacesStorageInsteadOfAdding() {
		Simulation sim = new Simulation(SimConfig.defaults());
		Building level1 = new Building(5, Building.WAREHOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		Building level2 = new Building(5, Building.WAREHOUSE, 2, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, level1, new Effects(0, 0, 0, 0, false, 512), items(1)));
		Village v = s.villages.get(0);
		sim.advance(s, 100);
		v.constructionQueue.add(new ConstructionJob(2, ConstructionJob.Type.UPGRADE, level2, new Effects(0, 0, 0, 0, false, 1024), items(1)));
		sim.advance(s, 200);
		assertEquals(256 + 1024, v.stockpile.capacity());
	}

	@Test
	void capacityDropTrimsStock() {
		Simulation sim = new Simulation(SimConfig.defaults());
		Building store = new Building(5, Building.WAREHOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, store, new Effects(0, 0, 0, 0, false, 512), items(1)));
		Village v = s.villages.get(0);
		sim.advance(s, 100);
		v.stockpile.add("minecraft:oak_log", 700);
		v.constructionQueue.add(new ConstructionJob(2, ConstructionJob.Type.DEMOLISH, store, Effects.NONE, items(1)));
		sim.advance(s, 200);
		assertEquals(256, v.stockpile.total());
	}

	@Test
	void demolishedTownHallShrinksRadius() {
		Simulation sim = new Simulation(SimConfig.defaults());
		Building hall = new Building(5, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		CivWorldState s = world(new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, new Effects(0, 0, 0, 80, true, 0), items(1)));
		Village v = s.villages.get(0);
		v.buildRadius = SimConfig.defaults().initialBuildRadius();
		sim.advance(s, 100);
		assertEquals(80, v.buildRadius);
		v.constructionQueue.add(new ConstructionJob(2, ConstructionJob.Type.DEMOLISH, hall, Effects.NONE, items(1)));
		sim.advance(s, 200);
		assertEquals(SimConfig.defaults().initialBuildRadius(), v.buildRadius);
	}

	@Test
	void dailyStepRaisesAStaleRadius() {
		Simulation sim = new Simulation(SimConfig.defaults());
		CivWorldState s = new CivWorldState();
		Village stale = new Village(1, "Old", new Pos(0, 64, 0), 1L);
		stale.buildRadius = 10;
		Village withHall = new Village(2, "Hall", new Pos(500, 64, 0), 1L);
		withHall.buildRadius = 10;
		withHall.buildingEffects.put(5, new Effects(0, 0, 0, 200, true, 0));
		s.villages.add(stale);
		s.villages.add(withHall);
		sim.advance(s, Time.DAY);
		assertEquals(SimConfig.defaults().initialBuildRadius(), stale.buildRadius);
		assertEquals(200, withHall.buildRadius);
	}

	@Test
	void warehouseRaisesCapacity() {
		Building store = new Building(5, Building.WAREHOUSE, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0);
		ConstructionJob job = new ConstructionJob(1, ConstructionJob.Type.BUILD, store, new Effects(0, 0, 0, 0, false, 512), items(1));
		CivWorldState s = world(job);
		new Simulation(SimConfig.defaults()).advance(s, 20 * 5);
		assertEquals(256 + 512, s.villages.get(0).stockpile.capacity());
	}
}
