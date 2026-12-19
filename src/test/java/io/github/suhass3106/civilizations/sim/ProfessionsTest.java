package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProfessionsTest {
	private static final String ARMORER = "minecraft:armorer";
	private static final String MASON = "minecraft:mason";

	private static Village village(String... professions) {
		Village village = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		village.food = 1_000_000;
		village.guaranteedProfessions.addAll(List.of(professions));
		for (int i = 0; i < professions.length; i++) {
			Citizen trader = adult(village, i + 1);
			trader.profession = professions[i];
			trader.tradeData = "{xp:3}";
		}
		village.jobTargets.put(Job.TRADER, professions.length);
		village.nextId = 100;
		return village;
	}

	private static Citizen adult(Village village, int id) {
		Citizen citizen = new Citizen(id, "C" + id, false, false);
		village.citizens.add(citizen);
		return citizen;
	}

	private static Optional<Citizen> holder(Village village, String profession) {
		return village.citizens.stream().filter(c -> !c.dead && profession.equals(c.profession)).findFirst();
	}

	@Test
	void villageHasTheGearTradesAndThreeOthers() {
		List<String> first = Professions.guaranteed(false, 1L);

		assertEquals(6, first.size());
		assertEquals(6, new HashSet<>(first).size());
		assertTrue(first.containsAll(Professions.GEAR));
		assertTrue(Professions.ALL.containsAll(first));
		assertEquals(first, Professions.guaranteed(false, 1L));
		assertNotEquals(new HashSet<>(first), new HashSet<>(Professions.guaranteed(false, 2L)));
	}

	@Test
	void capitalHasAllThirteen() {
		assertEquals(13, Professions.ALL.size());
		assertEquals(Professions.ALL, Professions.guaranteed(true, 1L));
	}

	@Test
	void lostProfessionReturnsAfterThreeDays() {
		Village village = village(ARMORER, MASON);
		adult(village, 10);
		adult(village, 11);
		CivWorldState state = new CivWorldState();
		state.villages.add(village);
		Simulation simulation = new Simulation(SimConfig.defaults());
		JobAssigner.assign(village);
		holder(village, ARMORER).orElseThrow().dead = true;

		simulation.advance(state, 2 * Simulation.DAY_TICKS);
		assertTrue(holder(village, ARMORER).isEmpty());

		simulation.advance(state, 3 * Simulation.DAY_TICKS);
		Citizen learner = holder(village, ARMORER).orElseThrow();
		assertEquals(11, learner.id);
		assertEquals(Job.TRADER, learner.job);
		assertNull(learner.tradeData);
		assertTrue(village.missingSince.isEmpty());
	}

	@Test
	void aWorkerLearnsTheProfessionIfNobodyIsIdle() {
		Village village = village(ARMORER);
		holder(village, ARMORER).orElseThrow().dead = true;
		Citizen farmer = adult(village, 10);
		farmer.job = Job.FARMER;

		Professions.restore(village, 1, 3);
		Professions.restore(village, 3, 3);

		assertEquals(ARMORER, farmer.profession);
	}

	@Test
	void childrenAndNitwitsDoNotLearn() {
		Village village = village(ARMORER);
		holder(village, ARMORER).orElseThrow().dead = true;
		village.citizens.add(new Citizen(10, "Kid", true, false));
		village.citizens.add(new Citizen(11, "Nit", false, true));

		Professions.restore(village, 1, 3);
		Professions.restore(village, 9, 3);

		assertTrue(holder(village, ARMORER).isEmpty());
	}

	@Test
	void otherJobsTakeCitizensWithoutAProfessionFirst() {
		Village village = village(ARMORER, MASON);
		adult(village, 10);
		village.jobTargets.put(Job.BUILDER, 1);

		JobAssigner.assign(village);

		assertEquals(2, village.citizens.stream().filter(c -> c.job == Job.TRADER).count());
		assertEquals(Job.BUILDER, village.citizens.get(2).job);
	}
}
