package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SimulationTest {
	private static final long DAY = 24000;
	private final Simulation sim = new Simulation(SimConfig.defaults());

	private static CivWorldState busyWorld() {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 99L);
		v.status = Village.Status.RULED;
		for (int i = 0; i < 4; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
		v.jobTargets.put(Job.FARMER, 2);
		v.jobTargets.put(Job.BUILDER, 1);
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), false, 8, 0));
		v.buildings.add(new Building(v.newId(), Building.WHEAT_FIELD, 1, new Pos(9, 64, 9), 0, Set.of(), false, 0, 1));
		v.treasury.deposit(50);
		List<WorkItem> work = new ArrayList<>();
		for (int i = 0; i < 3000; i++) {
			work.add(new WorkItem(WorkKind.PLACE, new Pos(i % 50, 65 + i / 50, 20), "minecraft:stone", 1));
		}
		Building hall = new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 20), 0, Set.of(), false, 0, 0);
		v.constructionQueue.add(new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, new Effects(0, 0, 0, 48, true, 0), work));
		JobAssigner.assign(v);
		s.villages.add(v);
		return s;
	}

	private static CivWorldState quietWorld() {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Quiet", new Pos(0, 64, 0), 1L);
		v.status = Village.Status.RULED;
		v.citizens.add(new Citizen(v.newId(), "Idle", false, false));
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), true, 1, 0));
		s.villages.add(v);
		return s;
	}

	@Test
	void determinism() {
		CivWorldState a = busyWorld();
		CivWorldState b = busyWorld();
		sim.advance(a, 5 * DAY + 123);
		sim.advance(b, 5 * DAY + 123);
		assertEquals(a, b);
	}

	@Test
	void fastForwardEquivalence() {
		CivWorldState once = busyWorld();
		CivWorldState steps = busyWorld();
		sim.advance(once, 3 * DAY);
		for (int day = 1; day <= 3; day++) {
			sim.advance(steps, day * DAY);
		}
		assertEquals(once, steps);
	}

	@Test
	void uneventSplitsAreEquivalent() {
		CivWorldState once = busyWorld();
		CivWorldState steps = busyWorld();
		sim.advance(once, 2 * DAY + 7);
		sim.advance(steps, 13);
		sim.advance(steps, DAY + 1);
		sim.advance(steps, 2 * DAY + 7);
		assertEquals(once, steps);
	}

	@Test
	void longAbsence() {
		CivWorldState once = busyWorld();
		CivWorldState steps = busyWorld();
		assertTimeoutPreemptively(Duration.ofSeconds(5), () -> sim.advance(once, 365 * DAY));
		for (int day = 1; day <= 365; day++) {
			sim.advance(steps, day * DAY);
		}
		assertEquals(once, steps);
	}

	@Test
	void queuedJobFinishesDuringAbsence() {
		CivWorldState s = busyWorld();
		sim.advance(s, 30 * DAY);
		Village v = s.villages.get(0);
		assertEquals(List.of(), v.constructionQueue);
		assertEquals(3000, v.backlog.size());
		assertEquals(48, v.buildRadius);
	}

	@Test
	void dailyStepAtDawnOnly() {
		CivWorldState s = quietWorld();
		sim.advance(s, 1);
		sim.advance(s, DAY - 1);
		assertEquals(0, s.villages.get(0).treasury.balance());
		sim.advance(s, DAY);
		assertEquals(2, s.villages.get(0).treasury.balance());
	}

	@Test
	void sleepingCrossesBoundariesOnce() {
		CivWorldState s = quietWorld();
		sim.advance(s, 23000);
		sim.advance(s, 49000);
		assertEquals(4, s.villages.get(0).treasury.balance());
	}

	@Test
	void goingBackwardsDoesNothing() {
		CivWorldState s = busyWorld();
		sim.advance(s, 2 * DAY);
		CivWorldState before = s.copy();
		sim.advance(s, DAY);
		assertEquals(before, s);
	}

	@Test
	void unclaimedVillagesDoNotRun() {
		CivWorldState s = quietWorld();
		s.villages.get(0).status = Village.Status.UNCLAIMED;
		sim.advance(s, 3 * DAY);
		assertEquals(0, s.villages.get(0).treasury.balance());
	}
}
