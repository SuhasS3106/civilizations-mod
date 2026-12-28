package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.air.Missions.Result;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MissionsTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String FIGHTER = "civilizations:fighter";
	private static final String BOMBER = "civilizations:bomber";
	private static final String TRANSPORT = "civilizations:transport_plane";
	private static final int FIELD = 7;
	private static final int HOUSE = 9;
	private static final int STEP = 20;
	private static final int LONGEST = 600;
	private static final RunwayPlan RUNWAY = new RunwayPlan(new Vec3d(9, 1, 8), new Vec3d(86, 1, 8),
		List.of(new Vec3d(15, 1, 29), new Vec3d(28, 1, 29)));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom own = scene.kingdom("Own", 6);
	private final Kingdom enemy = scene.kingdom("Enemy", 6);
	private final Village home = scene.capital(own);
	private final Village target = scene.capital(enemy);
	private long tick;

	MissionsTest() {
		airfield(home);
		airfield(target);
		build(target, HOUSE, Effects.NONE);
		Wars.declare(state, own, enemy, "test", 0);
	}

	private static void build(Village village, int id, Effects effects) {
		Pos origin = new Pos(village.centre.x() + id, 64, 20);
		village.buildings.add(new Building(id, "civilizations:house", 1, origin, 0, Set.of(origin), 0, 0));
		village.buildingEffects.put(id, effects);
	}

	private static void airfield(Village village) {
		build(village, FIELD, Effects.NONE.with(Works.airfield(RUNWAY)));
		Citizen pilot = village.citizens.getFirst();
		pilot.job = Job.STAFF;
		pilot.workplaceId = FIELD;
		village.stockpile = new Stockpile(100_000);
		village.stockpile.add(Goods.FUEL, 1000);
		village.stockpile.add(Goods.LIGHT_AMMUNITION, 1000);
		village.stockpile.add(Goods.HEAVY_AMMUNITION, 1000);
		village.food = 500;
	}

	private Craft craft(Kingdom kingdom, String type) {
		Craft craft = new Craft(state.military.newId(), type, type, kingdom.id, CraftMotion.at(new Vec3d(1, 64, 1), 0));
		craft.homeVillageId = kingdom.capitalId;
		state.military.crafts.add(craft);
		return craft;
	}

	private Result give(Craft craft, Kind kind, Village to) {
		return Missions.give(state, CATALOG, craft, kind, to, tick);
	}

	private void step() {
		tick += STEP;
		CraftLife.step(state, CATALOG, STEP);
		Missions.step(state, CATALOG, STEP);
		AirFire.step(state, CATALOG, tick, STEP);
	}

	private void flyHome(Craft craft) {
		for (int i = 0; i < LONGEST && craft.mission != null; i++) {
			step();
		}
		assertNull(craft.mission);
	}

	@Test
	void strikeDamagesAStructureAndTheBomberComesHome() {
		Craft bomber = craft(own, BOMBER);
		assertEquals(Result.GIVEN, give(bomber, Kind.STRIKE, target));
		double full = bomber.fuel;
		flyHome(bomber);
		assertTrue(target.buildings.size() < 2 || target.buildings.stream().anyMatch(building ->
			StructureHealth.stage(state, StructureId.building(target.id, building.id())) != Stage.WHOLE));
		assertTrue(bomber.fuel < full && bomber.fuel > 0, "fuel " + bomber.fuel);
		assertTrue(bomber.motion.position().subtract(new Vec3d(home.centre.x() + 7 + 15.5, 65, 49.5)).length() < 0.01);
	}

	@Test
	void anAircraftThatWaitsStaysAtTheBase() {
		Craft bomber = craft(own, BOMBER);
		assertEquals(Missions.Recall.NO_MISSION, Missions.callBack(state, CATALOG, bomber));
		give(bomber, Kind.STRIKE, target);
		assertEquals(Missions.Recall.STAYS_AT_THE_BASE, Missions.callBack(state, CATALOG, bomber));
		assertNull(bomber.mission);
	}

	@Test
	void anAircraftInTheAirComesBackWhenItIsCalled() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		step();
		assertEquals(Missions.Recall.STARTS_NOW, Missions.callBack(state, CATALOG, bomber));
		step();
		int bombs = bomber.heavyAmmunition;
		assertEquals(Missions.Recall.COMES_BACK, Missions.callBack(state, CATALOG, bomber));
		assertEquals(Missions.Recall.NO_MISSION, Missions.callBack(state, CATALOG, bomber));
		flyHome(bomber);
		assertEquals(bombs, bomber.heavyAmmunition);
	}

	@Test
	void aircraftComesHomeWhenOnlyTheAirfieldIsNearAPlayer() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		Airfield field = Airfield.homeOf(state, bomber, CATALOG.unit(BOMBER).orElseThrow()).orElseThrow();
		boolean cameDown = false;
		for (int i = 0; i < LONGEST && !cameDown; i++) {
			step();
			double way = bomber.motion.position().subtract(field.strip().start()).horizontalLength();
			cameDown = bomber.mission.manoeuvre() == Manoeuvre.APPROACH && way < 150;
		}
		assertTrue(cameDown);
		double left = -field.strip().along(bomber.motion.position());
		assertTrue(field.strip().aside(bomber.motion.position()) < 0.1);
		assertEquals(65 + left * Math.tan(Math.toRadians(9)), bomber.motion.position().y(), 0.1);
	}

	@Test
	void aircraftThatLosesItsBodyOnTheRunwayHasLanded() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		Airfield field = Airfield.homeOf(state, bomber, CATALOG.unit(BOMBER).orElseThrow()).orElseThrow();
		bomber.mission = bomber.mission.now(Manoeuvre.LAND);
		bomber.motion = CraftMotion.at(field.strip().point(55, 0), field.strip().yaw());
		step();
		assertNull(bomber.mission);
	}

	@Test
	void noBombWithoutAWar() {
		state.military.wars.clear();
		assertEquals(Result.NO_WAR, give(craft(own, BOMBER), Kind.STRIKE, target));
	}

	@Test
	void peaceSendsTheBomberHome() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		step();
		step();
		state.military.wars.clear();
		flyHome(bomber);
		assertEquals(Stage.WHOLE, StructureHealth.stage(state, StructureId.building(target.id, HOUSE)));
	}

	@Test
	void missionBeyondTheFuelIsRefused() {
		target.centre = new Pos(20_000, 64, 0);
		assertEquals(Result.OUT_OF_RANGE, give(craft(own, BOMBER), Kind.STRIKE, target));
		home.stockpile.remove(Goods.FUEL, 1000);
		target.centre = new Pos(2000, 64, 0);
		assertEquals(Result.NO_FUEL, give(craft(own, BOMBER), Kind.STRIKE, target));
	}

	@Test
	void damagedRunwayStopsFlights() {
		StructureHealth.damage(state, StructureId.building(home.id, FIELD), 1.5);
		assertEquals(Result.RUNWAY_DAMAGED, give(craft(own, BOMBER), Kind.STRIKE, target));
	}

	@Test
	void aircraftLandsOnADamagedAirfield() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		for (int i = 0; i < 5; i++) {
			step();
		}
		StructureHealth.damage(state, StructureId.building(home.id, FIELD), 1.5);
		flyHome(bomber);
		assertTrue(state.military.crafts.contains(bomber));
	}

	@Test
	void eachAircraftCanDoOnlyItsWork() {
		assertEquals(Result.WRONG_AIRCRAFT, give(craft(own, FIGHTER), Kind.STRIKE, target));
		assertEquals(Result.WRONG_AIRCRAFT, give(craft(own, BOMBER), Kind.PATROL, home));
		assertEquals(Result.NO_WAR, give(craft(own, TRANSPORT), Kind.TRANSPORT, target));
	}

	@Test
	void transportCarriesFoodToATown() {
		Village second = scene.village(own, 2);
		Craft plane = craft(own, TRANSPORT);
		assertEquals(Result.GIVEN, give(plane, Kind.TRANSPORT, second));
		assertEquals(300, home.food);
		flyHome(plane);
		assertEquals(200, second.food);
	}

	@Test
	void oneAircraftUsesTheRunway() {
		List<Craft> bombers = List.of(craft(own, BOMBER), craft(own, BOMBER), craft(own, BOMBER));
		bombers.forEach(bomber -> give(bomber, Kind.STRIKE, target));
		for (int i = 0; i < 10; i++) {
			step();
			assertTrue(bombers.stream().filter(b -> b.mission.manoeuvre().usesTheRunway()).count() <= 1);
		}
		assertTrue(bombers.stream().allMatch(b -> b.mission.manoeuvre() != Manoeuvre.WAIT));
	}

	@Test
	void interceptWaitsForTheEnemy() {
		Craft fighter = craft(own, FIGHTER);
		assertEquals(Result.GIVEN, give(fighter, Kind.INTERCEPT, home));
		step();
		step();
		assertEquals(Manoeuvre.WAIT, fighter.mission.manoeuvre());
		Craft raider = craft(enemy, BOMBER);
		assertEquals(Result.GIVEN, give(raider, Kind.STRIKE, home));
		for (int i = 0; i < 10; i++) {
			step();
		}
		assertTrue(fighter.mission == null || fighter.mission.manoeuvre() != Manoeuvre.WAIT);
	}

	@Test
	void fightersMakeABombRaidWeaker() {
		Craft raider = craft(enemy, BOMBER);
		give(raider, Kind.STRIKE, home);
		for (int i = 0; i < 4; i++) {
			give(craft(own, FIGHTER), Kind.INTERCEPT, home);
		}
		for (int i = 0; i < LONGEST; i++) {
			step();
		}
		assertFalse(state.military.crafts.contains(raider), "the bomber came home");
	}

	@Test
	void missionSurvivesACopy() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		step();
		assertEquals(bomber, bomber.copy());
	}

	@Test
	void lostAirfieldLosesTheAircraftInTheAir() {
		Craft bomber = craft(own, BOMBER);
		give(bomber, Kind.STRIKE, target);
		for (int i = 0; i < 5; i++) {
			step();
		}
		home.buildings.removeIf(building -> building.id() == FIELD);
		step();
		assertFalse(state.military.crafts.contains(bomber));
	}
}
