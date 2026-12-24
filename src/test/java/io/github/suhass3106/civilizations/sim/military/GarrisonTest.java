package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GarrisonTest {
	private static final Garrison.Units UNITS = new Garrison.Units("test:sword", "test:bow");

	private final ArmyScene scene = new ArmyScene();
	private Kingdom kingdom;
	private Village village;

	@BeforeEach
	void makeAVillage() {
		kingdom = scene.kingdom("A", 12);
		village = scene.capital(kingdom);
	}

	private void guards(int count) {
		village.citizens.stream().limit(count).forEach(citizen -> citizen.job = Job.GUARD);
	}

	private Army garrison() {
		return Garrison.of(scene.state, village, UNITS).orElseThrow();
	}

	private static List<String> units(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).map(soldier -> soldier.unitId).toList();
	}

	@Test
	void villageWithNoGuardsHasNoGarrison() {
		assertTrue(Garrison.of(scene.state, village, UNITS).isEmpty());
		assertTrue(scene.state.military.armies.isEmpty());
	}

	@Test
	void eachThirdGuardIsAnArcher() {
		guards(6);
		assertEquals(List.of("test:sword", "test:sword", "test:bow", "test:sword", "test:sword", "test:bow"),
			units(garrison()));
	}

	@Test
	void secondCallMakesNoSecondGarrison() {
		guards(3);
		Army first = garrison();
		assertEquals(first.id, garrison().id);
		assertEquals(1, scene.state.military.armies.size());
		assertEquals(3, units(first).size());
	}

	@Test
	void weaponsStayWhenAGuardDies() {
		guards(4);
		garrison();
		village.citizens.getFirst().dead = true;
		assertEquals(List.of("test:sword", "test:bow", "test:sword"), units(garrison()));
	}

	@Test
	void guardWithANewJobLeavesTheGarrison() {
		guards(3);
		garrison();
		Citizen third = village.citizens.get(2);
		third.job = Job.FARMER;
		Army army = garrison();
		assertEquals(List.of("test:sword", "test:sword"), units(army));
		assertEquals(Job.FARMER, third.job);
	}

	@Test
	void newKingdomGetsANewGarrison() {
		guards(3);
		Army before = garrison();
		Kingdom other = scene.kingdom("B", 1);
		kingdom.villageIds.remove(Integer.valueOf(village.id));
		Kingdoms.addVillage(scene.state, other, village);
		Army after = garrison();
		assertFalse(before.id == after.id);
		assertEquals(other.id, after.kingdomId);
		assertEquals(1, scene.state.military.armies.size());
	}

	@Test
	void alarmBelongsToOneVillage() {
		assertTrue(Alarm.raise(scene.state, village.id));
		assertFalse(Alarm.raise(scene.state, village.id));
		assertTrue(Alarm.active(scene.state, village.id));
		assertFalse(Alarm.active(scene.state, village.id + 1));
		assertTrue(Alarm.end(scene.state, village.id));
		assertFalse(Alarm.active(scene.state, village.id));
	}
}
