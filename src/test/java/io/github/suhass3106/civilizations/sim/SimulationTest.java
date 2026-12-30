package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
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
		for (int i = 0; i < 4; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
		v.jobTargets.put(Job.FARMER, 2);
		v.jobTargets.put(Job.BUILDER, 1);
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), 8, 0));
		Building field = new Building(v.newId(), Building.WHEAT_FIELD, 1, new Pos(9, 64, 9), 0, Set.of(), 0, 2);
		v.buildings.add(field);
		v.buildingEffects.put(field.id(), new Effects(0, 2, 12, 0, false, 0));
		v.treasury.deposit(50);
		List<WorkItem> work = new ArrayList<>();
		for (int i = 0; i < 3000; i++) {
			work.add(new WorkItem(WorkKind.PLACE, new Pos(i % 50, 65 + i / 50, 20), "minecraft:stone", 1));
		}
		Building hall = new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 20), 0, Set.of(), 0, 0);
		v.constructionQueue.add(new ConstructionJob(1, ConstructionJob.Type.BUILD, hall, new Effects(0, 0, 0, 80, true, 0), work));
		JobAssigner.assign(v);
		s.villages.add(v);
		return s;
	}

	private static CivWorldState quietWorld() {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Quiet", new Pos(0, 64, 0), 1L);
		v.citizens.add(new Citizen(v.newId(), "Idle", false, false));
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), 1, 0));
		s.villages.add(v);
		return s;
	}

	private static CivWorldState unhappyWorld() {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Unhappy", new Pos(0, 64, 0), 5L);
		v.taxRate = Taxes.MAX_TAX_RATE;
		for (int i = 0; i < 6; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
		v.approval.set(15);
		s.villages.add(v);
		return s;
	}

	private static CivWorldState unclaimedWorld() {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Wild", new Pos(0, 64, 0), 3L);
		s.villages.add(v);
		Kingdom k = new Kingdom(1);
		k.villageIds.add(v.id);
		k.capitalId = v.id;
		k.reputation.put(new PlayerRef(new java.util.UUID(0, 1)), 100);
		s.kingdoms.add(k);
		return s;
	}

	@Test
	void reputationDecaysInUnclaimedVillage() {
		CivWorldState once = unclaimedWorld();
		CivWorldState steps = unclaimedWorld();
		sim.advance(once, 20 * DAY);
		for (int day = 1; day <= 20; day++) {
			sim.advance(steps, day * DAY);
		}
		assertEquals(once, steps);
		assertTrue(once.kingdoms.get(0).reputation.values().iterator().next() < 100);
	}

	@Test
	void lowApprovalFastForwardEquivalence() {
		CivWorldState once = unhappyWorld();
		CivWorldState steps = unhappyWorld();
		sim.advance(once, 3 * DAY);
		for (int day = 1; day <= 3; day++) {
			sim.advance(steps, day * DAY);
		}
		assertEquals(once, steps);
		assertTrue(once.villages.get(0).citizens.size() < 6);
	}

	private static CivWorldState growingWorld() {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Grow", new Pos(0, 64, 0), 7L);
		v.autoGrowth = true;
		v.buildings.add(new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), 0, 0));
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), 2, 0));
		Building field = new Building(v.newId(), Building.WHEAT_FIELD, 1, new Pos(9, 64, 9), 0, Set.of(), 0, 2);
		v.buildings.add(field);
		v.buildingEffects.put(field.id(), new Effects(0, 2, 100, 0, false, 0));
		for (int i = 0; i < 2; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
		v.jobTargets.put(Job.FARMER, 2);
		JobAssigner.assign(v);
		v.treasury.deposit(500);
		s.villages.add(v);
		return s;
	}

	@Test
	void needFastForwardEquivalence() {
		CivWorldState once = growingWorld();
		CivWorldState steps = growingWorld();
		sim.advance(once, 3 * DAY);
		for (int day = 1; day <= 3; day++) {
			sim.advance(steps, day * DAY);
		}
		assertEquals(once, steps);
		assertEquals(io.github.suhass3106.civilizations.sim.growth.Need.BEDS, once.villages.get(0).need);
	}

	@Test
	void growthStateIsBoundedOverThirtyDays() {
		CivWorldState world = growingWorld();
		long before = world.villages.get(0).treasury.balance();
		sim.advance(world, 30 * DAY);
		Village v = world.villages.get(0);
		assertTrue(v.need != null);
		assertEquals(null, v.growthJobId);
		assertTrue(v.treasury.balance() >= before);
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
	void effectsSetStorageAndRadius() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 99L);
		v.buildingEffects.put(3, new Effects(0, 0, 0, 80, false, 100));
		Simulation.applyEffects(v, SimConfig.defaults());
		assertEquals(80, v.buildRadius);
		assertEquals(SimConfig.defaults().stockpileBaseCapacity() + 100, v.stockpile.capacity());
	}

	@Test
	void ledgerFastForwardEquivalence() {
		CivWorldState once = busyWorld();
		CivWorldState steps = busyWorld();
		sim.advance(once, 3 * DAY);
		for (int day = 1; day <= 3; day++) {
			sim.advance(steps, day * DAY);
		}
		assertEquals(3, once.villages.get(0).ledger.size());
		assertEquals(List.copyOf(once.villages.get(0).ledger), List.copyOf(steps.villages.get(0).ledger));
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
	void railBuildersDoNotWorkOnTheTownQueue() {
		CivWorldState s = busyWorld();
		Village v = s.villages.get(0);
		RailEdge edge = new RailEdge(s.rail.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(500, 64, 0))));
		edge.status = EdgeStatus.BUILDING;
		s.rail.edges.add(edge);
		v.citizens.stream().filter(c -> c.job == Job.BUILDER).forEach(c -> c.railEdgeId = edge.id);
		sim.advance(s, 2000);
		assertEquals(0, v.constructionQueue.get(0).nextIndex());
		assertEquals(List.of(), v.backlog);
		assertTrue(edge.builtDistance > 0);
	}

	@Test
	void queuedJobFinishesDuringAbsence() {
		CivWorldState s = busyWorld();
		sim.advance(s, 30 * DAY);
		Village v = s.villages.get(0);
		assertEquals(List.of(), v.constructionQueue);
		assertEquals(3000, v.backlog.size());
		assertEquals(80, v.buildRadius);
	}

	@Test
	void dailyStepAtDawnOnly() {
		CivWorldState s = quietWorld();
		sim.advance(s, 1);
		sim.advance(s, DAY - 1);
		assertEquals(0, s.villages.get(0).treasury.balance());
		sim.advance(s, DAY);
		assertEquals(1, s.villages.get(0).treasury.balance());
	}

	@Test
	void sleepingCrossesBoundariesOnce() {
		CivWorldState s = quietWorld();
		sim.advance(s, 23000);
		sim.advance(s, 49000);
		assertEquals(2, s.villages.get(0).treasury.balance());
	}

	@Test
	void bigJumpRunsOneDayPerCall() {
		CivWorldState s = quietWorld();
		sim.advanceAtMostOneDay(s, 10 * DAY);
		assertEquals(DAY, s.lastTick);
		assertEquals(1, s.villages.get(0).treasury.balance());
	}

	@Test
	void repeatedCappedCallsEqualOneBigAdvance() {
		CivWorldState once = busyWorld();
		CivWorldState capped = busyWorld();
		sim.advance(once, 10 * DAY);
		for (int call = 0; call < 10; call++) {
			sim.advanceAtMostOneDay(capped, 10 * DAY);
		}
		assertEquals(once, capped);
	}

	@Test
	void smallJumpIsNotCapped() {
		CivWorldState s = quietWorld();
		sim.advanceAtMostOneDay(s, 500);
		assertEquals(500, s.lastTick);
	}

	@Test
	void goingBackwardsDoesNothing() {
		CivWorldState s = busyWorld();
		sim.advance(s, 2 * DAY);
		CivWorldState before = s.copy();
		sim.advance(s, DAY);
		assertEquals(before, s);
	}

	private static CivWorldState builderWorld(int jobs) {
		CivWorldState s = new CivWorldState();
		Village v = new Village(1, "Builders", new Pos(0, 64, 0), 1L);
		v.citizens.add(new Citizen(v.newId(), "B", false, false));
		v.jobTargets.put(Job.BUILDER, 1);
		for (int j = 1; j <= jobs; j++) {
			List<WorkItem> work = new ArrayList<>();
			for (int i = 0; i < 10; i++) {
				work.add(new WorkItem(WorkKind.PLACE, new Pos(i, 65, j), "minecraft:stone", 1));
			}
			Building target = new Building(v.newId(), Building.HOUSE, 1, new Pos(0, 64, 10 * j), 0, Set.of(), 2, 0);
			v.constructionQueue.add(new ConstructionJob(j, ConstructionJob.Type.BUILD, target, Effects.NONE, work));
		}
		JobAssigner.assign(v);
		s.villages.add(v);
		return s;
	}

	@Test
	void labourMultiplierRejectsNaNAndInfinity() {
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
			() -> sim.setLabourMultiplier(Double.NaN));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
			() -> sim.setLabourMultiplier(Double.POSITIVE_INFINITY));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
			() -> sim.setLabourMultiplier(0));
	}

	@Test
	void labourMultiplierScalesWork() {
		CivWorldState plain = builderWorld(1);
		CivWorldState fast = builderWorld(1);
		Simulation boosted = new Simulation(SimConfig.defaults());
		boosted.setLabourMultiplier(2);
		sim.advance(plain, 100);
		boosted.advance(fast, 100);
		int base = plain.villages.get(0).constructionQueue.get(0).nextIndex();
		int doubled = fast.villages.get(0).constructionQueue.get(0).nextIndex();
		assertTrue(base > 0);
		assertTrue(Math.abs(doubled - 2 * base) <= 1, base + " vs " + doubled);
	}

	@Test
	void finishJobCompletesAnyQueuedJob() {
		CivWorldState s = builderWorld(2);
		Village v = s.villages.get(0);
		assertTrue(sim.finishJob(v, 2));
		assertEquals(1, v.constructionQueue.size());
		assertEquals(1, v.constructionQueue.get(0).id);
		assertEquals(0, v.constructionQueue.get(0).nextIndex());
		assertEquals(10, v.backlog.size());
		assertEquals(1, v.buildings.size());
		assertEquals(java.util.Set.of(v.buildings.getFirst().id()), v.unstocked);
		assertFalse(sim.finishJob(v, 999));
	}

	@Test
	void removedOutpostIsNotTickedAfterClaimsSettle() {
		CivWorldState s = new CivWorldState();
		io.github.suhass3106.civilizations.sim.Kingdom first =
			io.github.suhass3106.civilizations.sim.kingdom.Kingdoms.create(s, "First", 1);
		io.github.suhass3106.civilizations.sim.Kingdom second =
			io.github.suhass3106.civilizations.sim.kingdom.Kingdoms.create(s, "Second", 2);
		s.claimedLands.put("forest:1:1", first.id);
		Village parent = new Village(1, "Parent", new Pos(0, 64, 0), 1L);
		s.villages.add(parent);
		io.github.suhass3106.civilizations.sim.kingdom.Kingdoms.addVillage(s, second, parent);
		Village outpost = new Village(2, "Outpost", new Pos(200, 64, 0), 2L);
		outpost.kind = io.github.suhass3106.civilizations.sim.VillageKind.OUTPOST;
		outpost.parentId = parent.id;
		outpost.districtKey = "forest:1:1";
		outpost.buildings.add(new Building(1, "civilizations:outpost", 1, new Pos(200, 64, 0), 0, Set.of(), 0, 0));
		s.villages.add(outpost);
		io.github.suhass3106.civilizations.sim.kingdom.Kingdoms.addVillage(s, second, outpost);

		sim.advance(s, DAY);
		assertFalse(s.villages.contains(outpost));
		assertTrue(outpost.ledger.isEmpty());
	}

	private static CivWorldState campOf(int campId, int parentId) {
		CivWorldState state = new CivWorldState();
		Village parent = new Village(parentId, "Parent", new Pos(0, 64, 0), 1L);
		for (int i = 0; i < 10; i++) {
			parent.citizens.add(new Citizen(parent.newId(), "C" + i, false, false));
		}
		parent.food = 1000;
		parent.jobTargets.clear();
		Village camp = new Village(campId, "Camp", new Pos(500, 64, 0), 1L);
		camp.kind = VillageKind.OUTPOST;
		camp.parentId = parentId;
		camp.districtKey = "d1";
		camp.resource = Resource.WOOD;
		camp.buildings.add(new Building(50, "civilizations:lumber_camp", 1, new Pos(500, 64, 0), 0, Set.of(), 0, 4));
		camp.buildings.add(new Building(51, "civilizations:bunkhouse", 1, new Pos(510, 64, 0), 0, Set.of(), 10, 0));
		camp.buildingEffects.put(50, new Effects(0, 4, 0, 0, false, 0, 0, "civilizations:wood", 40));
		Kingdom kingdom = new Kingdom(1);
		kingdom.villageIds.addAll(List.of(parentId, campId));
		kingdom.capitalId = parentId;
		state.kingdoms.add(kingdom);
		state.claimedLands.put("d1", 1);
		state.villages.addAll(List.of(parent, camp));
		return state;
	}

	@Test
	void aTownHasItsDayAfterACampRecruitsFromIt() {
		CivWorldState state = campOf(1, 2);
		new Simulation(SimConfig.defaults()).advance(state, Simulation.DAY_TICKS);
		assertTrue(state.villages.getFirst().citizens.size() < 10, "the camp recruited");
		assertTrue(state.villages.getFirst().food < 1000, "the town ate");
	}
}
