package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JobTargetsTest {
	private static Village village(int adults, int children) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		for (int id = 1; id <= adults; id++) {
			v.citizens.add(new Citizen(id, "A" + id, false, false));
		}
		for (int id = 0; id < children; id++) {
			v.citizens.add(new Citizen(100 + id, "C" + id, true, false));
		}
		return v;
	}

	@Test
	void aTargetUsesOnlyAdultsThatOtherTargetsLeave() {
		Village v = village(9, 0);
		v.jobTargets.put(Job.FARMER, 6);
		assertEquals(3, JobTargets.clamp(v, Job.BUILDER, 7));
	}

	@Test
	void workingTradersAreNotFreeForOtherJobs() {
		Village v = village(5, 0);
		Citizen trader = v.citizens.get(0);
		trader.profession = "minecraft:mason";
		v.jobTargets.put(Job.TRADER, 4);
		JobAssigner.assign(v);
		assertEquals(4, JobTargets.clamp(v, Job.FARMER, 9));
	}

	@Test
	void childrenAreNotCounted() {
		Village v = village(2, 3);
		assertEquals(2, JobTargets.clamp(v, Job.BUILDER, 5));
	}

	@Test
	void aNegativeRequestIsZero() {
		assertEquals(0, JobTargets.clamp(village(3, 0), Job.BUILDER, -2));
	}

	@Test
	void targetsAboveTheAdultsAreReducedInReverseFillOrder() {
		Village v = village(9, 0);
		v.jobTargets.put(Job.BUILDER, 7);
		v.jobTargets.put(Job.FARMER, 9);
		JobTargets.fit(v);
		assertEquals(7, v.jobTargets.get(Job.BUILDER));
		assertEquals(2, v.jobTargets.get(Job.FARMER));
	}

	@Test
	void assignmentFitsOldTargets() {
		Village v = village(3, 0);
		v.jobTargets.put(Job.BUILDER, 2);
		v.jobTargets.put(Job.FARMER, 2);
		JobAssigner.assign(v);
		assertEquals(1, v.jobTargets.get(Job.FARMER));
	}

	@Test
	void staffTargetSharesFreeAdultsWithBuilderAndFarmer() {
		Village v = village(6, 0);
		v.jobTargets.put(Job.BUILDER, 2);
		v.jobTargets.put(Job.FARMER, 1);
		assertEquals(3, JobTargets.clamp(v, Job.STAFF, 5));
		v.jobTargets.put(Job.STAFF, 5);
		JobTargets.fit(v);
		assertEquals(3, v.jobTargets.get(Job.STAFF));
	}
}
