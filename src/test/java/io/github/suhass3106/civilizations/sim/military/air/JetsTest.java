package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.air.Missions.Result;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.WingMovement;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.List;
import org.junit.jupiter.api.Test;

class JetsTest {
	private static final String JET = "civilizations:jet_fighter";
	private static final String FIGHTER = "civilizations:fighter";
	private static final MovementProfile PROFILE =
		CraftShape.of(TestCatalogs.real().unit(JET).orElseThrow()).profile();
	private static final RunwayPlan LONG = new RunwayPlan(new Vec3d(9, 1, 10), new Vec3d(134, 1, 10),
		List.of(new Vec3d(48, 1, 38), new Vec3d(64, 1, 38)));
	private static final RunwayPlan SHORT = new RunwayPlan(new Vec3d(9, 1, 8), new Vec3d(86, 1, 8),
		List.of(new Vec3d(15, 1, 29), new Vec3d(28, 1, 29)));
	private static final Strip STRIP = new Strip(new Vec3d(0, 0, 0), new Vec3d(0, 0, 125));
	private static final Vec3d FAR = new Vec3d(300, 0, 2000);
	private static final int LONGEST = 6000;

	private record Land(int readyTo) implements MotionGround {
		@Override
		public double height(double x, double z) {
			return 0;
		}

		@Override
		public double waterDepth(double x, double z) {
			return 0;
		}

		@Override
		public boolean ready(int chunkX, int chunkZ) {
			return chunkZ <= readyTo;
		}
	}

	private static final Land EVERYWHERE = new Land(Integer.MAX_VALUE);

	private final WingMovement movement = new WingMovement();
	private CraftMotion motion = CraftMotion.at(STRIP.start(), STRIP.yaw());
	private Manoeuvre manoeuvre = Manoeuvre.TAKE_OFF;

	private void tick(Vec3d target) {
		manoeuvre = Flight.next(manoeuvre, motion, target, STRIP, EVERYWHERE);
		CraftControl control = Flight.steer(manoeuvre, motion, target, STRIP, PROFILE, EVERYWHERE);
		motion = movement.step(motion, control, PROFILE, EVERYWHERE);
	}

	@Test
	void jetTakeOffFitsTheRunway() {
		for (int i = 0; i < LONGEST && motion.position().y() <= 0.01; i++) {
			tick(FAR);
		}
		assertTrue(motion.position().y() > 0);
		assertTrue(STRIP.along(motion.position()) <= STRIP.length(), "left at " + STRIP.along(motion.position()));
	}

	@Test
	void jetLandsOnItsRunway() {
		for (int i = 0; i < LONGEST && manoeuvre != Manoeuvre.CRUISE; i++) {
			tick(FAR);
		}
		manoeuvre = Manoeuvre.RETURN;
		for (int i = 0; i < LONGEST && !Flight.hasLanded(manoeuvre, motion, EVERYWHERE); i++) {
			tick(STRIP.start());
		}
		assertTrue(Flight.hasLanded(manoeuvre, motion, EVERYWHERE), manoeuvre + " " + motion);
		assertTrue(STRIP.along(motion.position()) <= STRIP.length(), "stopped at " + STRIP.along(motion.position()));
	}

	@Test
	void anAircraftOnACarrierIsRefusedAndGoesHomeWhenAnAirfieldExists() {
		AirScene scene = new AirScene(SHORT);
		Craft carrier = scene.craft(scene.own, "civilizations:aircraft_carrier");
		carrier.crew.put("driver", scene.scene.squad(scene.own, 4).members.getFirst().id);
		Craft fighter = scene.craft(scene.own, "civilizations:fighter");
		scene.home.buildings.clear();
		scene.home.buildingEffects.clear();
		assertEquals(Result.ON_A_CARRIER, scene.give(fighter, Kind.PATROL));
		assertEquals(Result.ON_A_CARRIER,
			Missions.check(scene.state, AirScene.CATALOG, fighter, Kind.PATROL, fighter.motion.position()));
		assertNull(fighter.mission);
		assertEquals(0, fighter.fuel);
		Village other = scene.scene.village(scene.own, 10);
		AirScene.field(other, SHORT);
		CarrierDeck.sendHome(scene.state, AirScene.CATALOG, carrier);
		assertEquals(other.id, fighter.homeVillageId);
		assertEquals(Result.GIVEN, scene.give(fighter, Kind.PATROL));
	}

	@Test
	void jetDoesNotUseAShortRunway() {
		AirScene scene = new AirScene(SHORT);
		assertEquals(Result.NO_AIRFIELD, scene.give(scene.craft(scene.own, JET), Kind.PATROL));
		assertEquals(Result.GIVEN, scene.give(scene.craft(scene.own, FIGHTER), Kind.PATROL));
		AirScene modern = new AirScene(LONG);
		assertEquals(Result.GIVEN, modern.give(modern.craft(modern.own, JET), Kind.PATROL));
	}

	@Test
	void jetSlowsBeforeMissingLand() {
		int lastReady = 20;
		Land land = new Land(lastReady);
		motion = new CraftMotion(new Vec3d(0, 80, 0), 0, 0, 0, PROFILE.maxSpeed());
		CraftControl ahead = new CraftControl(1, 0, 0, 0, false);
		for (int i = 0; i < LONGEST; i++) {
			motion = movement.step(motion, ahead, PROFILE, land);
			assertTrue(motion.position().z() < (lastReady + 1) * 16, "flew into missing land");
		}
	}

	@Test
	void jetFightsWithMissilesThenGuns() {
		AirScene scene = new AirScene(LONG);
		Craft jet = scene.inTheAir(scene.own, JET, new Vec3d(0, 120, 0));
		Craft enemy = scene.inTheAir(scene.enemy, "civilizations:bomber", new Vec3d(0, 120, 60));
		jet.heavyAmmunition = 4;
		jet.lightAmmunition = 120;
		for (int i = 0; i < 40 && jet.heavyAmmunition > 0; i++) {
			scene.fire();
		}
		assertEquals(0, jet.heavyAmmunition);
		int light = jet.lightAmmunition;
		enemy.partHealth.clear();
		if (!scene.state.military.crafts.contains(enemy)) {
			scene.inTheAir(scene.enemy, "civilizations:bomber", new Vec3d(0, 120, 60));
		}
		scene.fire();
		assertTrue(jet.lightAmmunition < light);
	}

	@Test
	void airStrikeFirstAttacksRadarAndRunways() {
		AirScene scene = new AirScene(LONG);
		AirScene.build(scene.target, 1, "civilizations:house", Effects.NONE);
		AirScene.build(scene.target, 30, "civilizations:test_radar", Effects.NONE.with(Works.radar(20, 1500)));
		Craft bomber = scene.craft(scene.own, "civilizations:jet_bomber");
		KingAir.daily(scene.state, AirScene.CATALOG, 0);
		assertEquals(Missions.middle(scene.target), bomber.mission.target());
		bomber.mission = null;
		scene.state.military.research.computeIfAbsent(scene.own.id, id -> new ResearchState()).finished
			.add("air_strike_first");
		KingAir.daily(scene.state, AirScene.CATALOG, 0);
		assertEquals(scene.target.centre.x() + 30, bomber.mission.target().x());
		scene.target.buildings.removeIf(building -> building.id() == 30);
		bomber.mission = null;
		KingAir.daily(scene.state, AirScene.CATALOG, 0);
		assertEquals(scene.target.centre.x() + AirScene.FIELD, bomber.mission.target().x());
	}

	@Test
	void propellerAircraftCanStillHide() {
		assertTrue(TestCatalogs.real().unit(FIGHTER).orElseThrow().movement().speed() < PROFILE.maxSpeed());
		assertFalse(PROFILE.minSpeed() <= 0.9);
	}
}
