package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class JobAssignerTest {
	private static Village village(Citizen... citizens) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		v.citizens.addAll(List.of(citizens));
		return v;
	}

	private static Citizen adult(int id) {
		return new Citizen(id, "C" + id, false, false);
	}

	private static long count(Village v, Job job) {
		return v.citizens.stream().filter(c -> c.job == job).count();
	}

	@Test
	void overridesStick() {
		Citizen c = adult(1);
		c.jobOverride = Job.BUILDER;
		Village v = village(c);
		v.jobTargets.put(Job.BUILDER, 0);
		JobAssigner.assign(v);
		assertEquals(Job.BUILDER, c.job);
	}

	@Test
	void overridesCountTowardTargets() {
		Citizen fixed = adult(1);
		fixed.jobOverride = Job.BUILDER;
		Village v = village(fixed, adult(2));
		v.jobTargets.put(Job.BUILDER, 1);
		JobAssigner.assign(v);
		assertEquals(1, count(v, Job.BUILDER));
		assertEquals(Job.IDLE, v.citizens.get(1).job);
	}

	@Test
	void targetsAboveCitizensFillInOrder() {
		Village v = village(adult(1), adult(2), adult(3));
		v.jobTargets.put(Job.BUILDER, 2);
		v.jobTargets.put(Job.FARMER, 2);
		JobAssigner.assign(v);
		assertEquals(2, count(v, Job.BUILDER));
		assertEquals(1, count(v, Job.FARMER));
		assertEquals(0, count(v, Job.IDLE));
	}

	@Test
	void nitwitsAreNeverTraders() {
		Village v = village(new Citizen(1, "Nit", false, true));
		v.jobTargets.put(Job.TRADER, 1);
		JobAssigner.assign(v);
		assertEquals(Job.IDLE, v.citizens.get(0).job);
	}

	@Test
	void onlyCitizensWithAProfessionFillTraderSlots() {
		Citizen plain = adult(1);
		Citizen seller = adult(2);
		seller.profession = "minecraft:mason";
		Village v = village(plain, seller);
		v.jobTargets.put(Job.TRADER, 2);
		JobAssigner.assign(v);
		assertEquals(Job.IDLE, plain.job);
		assertEquals(Job.TRADER, seller.job);
	}

	@Test
	void nitwitsCanBuild() {
		Village v = village(new Citizen(1, "Nit", false, true));
		v.jobTargets.put(Job.BUILDER, 1);
		JobAssigner.assign(v);
		assertEquals(Job.BUILDER, v.citizens.get(0).job);
	}

	@Test
	void childrenGetNoJob() {
		Village v = village(new Citizen(1, "Kid", true, false));
		v.jobTargets.put(Job.BUILDER, 1);
		JobAssigner.assign(v);
		assertEquals(Job.IDLE, v.citizens.get(0).job);
	}

	@Test
	void deadCitizensAreSkipped() {
		Citizen dead = adult(1);
		dead.dead = true;
		Village v = village(dead, adult(2));
		v.jobTargets.put(Job.BUILDER, 1);
		JobAssigner.assign(v);
		assertEquals(Job.BUILDER, v.citizens.get(1).job);
	}

	@Test
	void assignmentIsStable() {
		Village v = village(adult(1), adult(2), adult(3));
		v.jobTargets.put(Job.FARMER, 2);
		JobAssigner.assign(v);
		Village first = v.copy();
		JobAssigner.assign(v);
		assertTrue(first.sameContent(v));
	}

	@Test
	void nitwitTraderOverrideIsIgnored() {
		Citizen nitwit = new Citizen(1, "Nit", false, true);
		nitwit.jobOverride = Job.TRADER;
		Village v = village(nitwit);
		v.jobTargets.put(Job.BUILDER, 1);
		JobAssigner.assign(v);
		assertEquals(Job.BUILDER, nitwit.job);
		assertEquals(Job.TRADER, nitwit.jobOverride);
	}

	@Test
	void staffTargetAssignsStaffJobAndWorkplace() {
		Village v = village(adult(1), adult(2));
		Building hall = new Building(1, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, java.util.Set.of(), 0, 0);
		v.buildings.add(hall);
		v.buildingEffects.put(hall.id(), new io.github.suhass3106.civilizations.sim.construction.Effects(0, 0, 0, 80, true, 0, 2));
		v.jobTargets.put(Job.STAFF, 2);
		JobAssigner.assign(v);
		assertEquals(2, count(v, Job.STAFF));
		assertEquals(hall.id(), v.citizens.get(0).workplaceId);
		assertEquals(hall.id(), v.citizens.get(1).workplaceId);
	}

	@Test
	void guardUsesFillOrderBetweenFarmerAndStaff() {
		Village v = village(adult(1), adult(2), adult(3));
		Building hall = new Building(1, Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, java.util.Set.of(), 0, 0);
		v.buildings.add(hall);
		v.buildingEffects.put(hall.id(), new io.github.suhass3106.civilizations.sim.construction.Effects(0, 0, 0, 80, true, 0, 2));
		v.jobTargets.put(Job.FARMER, 1);
		v.jobTargets.put(Job.GUARD, 1);
		v.jobTargets.put(Job.STAFF, 2);
		JobAssigner.assign(v);
		assertEquals(1, count(v, Job.FARMER));
		assertEquals(1, count(v, Job.GUARD));
		assertEquals(1, count(v, Job.STAFF));
	}
}
