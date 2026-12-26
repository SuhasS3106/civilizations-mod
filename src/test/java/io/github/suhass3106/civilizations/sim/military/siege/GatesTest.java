package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GatesTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 20);
	private final Kingdom brenn = scene.kingdom("Brenn", 20);
	private final Village town = scene.capital(brenn);
	private final Gate gate = Gates.place(state, town.id, new Pos(town.centre.x() - 40, 64, 0), false, 5, 6)
		.orElseThrow();

	@BeforeEach
	void war() {
		Wars.declare(state, arden, brenn, "test", 0);
		town.buildRadius = 64;
		town.walled = true;
	}

	private Gate now() {
		return Gates.of(state, town.id).getFirst();
	}

	private Army marchToTheTown() {
		Squad squad = scene.squad(arden, 4);
		Army army = state.military.armies.getLast();
		Vec3d middle = new Vec3d(town.centre.x(), 64, 0);
		Vec3d start = middle.add(new Vec3d(-300, 0, 0));
		squad.members.forEach(soldier -> soldier.position = start);
		Marches.start(state, army.id, March.straight(start, middle, 1), Order.Giver.NOBODY);
		for (int step = 0; step < 500 && army.march != null; step++) {
			Marches.advance(state, CATALOG, 20);
		}
		return army;
	}

	private double distanceToTheMiddle(Army army) {
		return Math.abs(army.squads.getFirst().members.getFirst().position.x() - town.centre.x());
	}

	@Test
	void openingAbove9By9IsRefused() {
		assertTrue(Gates.place(state, town.id, gate.corner(), true, 10, 6).isEmpty());
		assertTrue(Gates.place(state, town.id, gate.corner(), true, 9, 10).isEmpty());
		assertTrue(Gates.place(state, town.id, gate.corner(), true, 9, 9).isPresent());
	}

	@Test
	void onlyFriendsOpenIt() {
		assertFalse(Gates.turn(state, gate.id(), arden.id));
		assertFalse(now().open());
		assertTrue(Gates.turn(state, gate.id(), brenn.id));
		assertTrue(now().open());
	}

	@Test
	void alarmClosesTheGate() {
		Gates.turn(state, gate.id(), brenn.id);
		Alarm.raise(state, town.id);
		assertFalse(now().open());
	}

	@Test
	void closedGateKeepsAnArmyOut() {
		Army army = marchToTheTown();
		assertNull(army.march);
		assertTrue(distanceToTheMiddle(army) >= town.buildRadius);
	}

	@Test
	void brokenGateLetsAnArmyIn() {
		Gates.damage(state, gate.id(), gate.full());
		assertTrue(now().broken());
		assertTrue(distanceToTheMiddle(marchToTheTown()) < 5);
	}

	@Test
	void townWithoutAGateIsOpen() {
		Gates.remove(state, gate.id());
		assertTrue(distanceToTheMiddle(marchToTheTown()) < 5);
	}

	@Test
	void closedGateWithoutAWallDoesNotKeepAnArmyOut() {
		town.walled = false;
		assertFalse(Gates.keepOut(state, town.id, arden.id));
		assertTrue(distanceToTheMiddle(marchToTheTown()) < 5);
	}

	@Test
	void citizensRepairTheGate() {
		Gates.damage(state, gate.id(), 5);
		StructureHealth.daily(state);
		assertEquals(0, now().lost());
	}

	private Craft besiegingTank() {
		Squad squad = scene.squad(arden, 4);
		Vec3d place = new Vec3d(town.centre.x() - 100, 64, 0);
		squad.members.forEach(soldier -> soldier.position = place);
		Craft tank = new Craft(state.military.newId(), "Tank", "testpack:test_tank", arden.id, CraftMotion.at(place, 0));
		tank.crew.put("driver", squad.members.getFirst().id);
		tank.heavyAmmunition = 100;
		state.military.crafts.add(tank);
		squad.crafts.add(tank.id);
		return tank;
	}

	@Test
	void siegeWeaponsBreakTheGateFirstAndThenBuildings() {
		town.buildings.add(new Building(700, Building.HOUSE, 1, new Pos(town.centre.x(), 64, 0), 0,
			Set.of(new Pos(town.centre.x(), 64, 0)), 2, 0));
		town.buildingEffects.put(700, Effects.NONE);
		Craft tank = besiegingTank();
		StructureId house = StructureId.building(town.id, 700);
		Bombardment.daily(state, CATALOG);
		assertTrue(now().lost() > 0);
		assertEquals(Stage.WHOLE, StructureHealth.stage(state, house));
		assertEquals(100 - Bombardment.SHOTS_IN_A_DAY, tank.heavyAmmunition);
		Bombardment.daily(state, CATALOG);
		assertTrue(now().broken());
		assertEquals(Stage.RUIN, StructureHealth.stage(state, house));
	}

	@Test
	void noAmmunitionMeansNoDamage() {
		besiegingTank().heavyAmmunition = 0;
		Bombardment.daily(state, CATALOG);
		assertEquals(0, now().lost());
	}

	@Test
	void noDamageWithoutAWar() {
		besiegingTank();
		state.military.wars.clear();
		Bombardment.daily(state, CATALOG);
		assertNotNull(now());
		assertEquals(0, now().lost());
	}
}
