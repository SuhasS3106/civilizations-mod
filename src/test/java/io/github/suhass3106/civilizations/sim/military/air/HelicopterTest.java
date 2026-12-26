package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.air.Missions.Result;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.military.battle.Encounters;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.HoverMovement;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.news.Radio;
import io.github.suhass3106.civilizations.sim.military.news.SquadSight;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.DoubleBinaryOperator;
import org.junit.jupiter.api.Test;

class HelicopterTest {
	private static final String HELICOPTER = "civilizations:helicopter";
	private static final String DRONE = "civilizations:drone";
	private static final String RIFLEMAN = "civilizations:rifleman";
	private static final String SPECIAL_FORCES = "civilizations:special_forces";
	private static final UnitType TYPE = AirScene.CATALOG.unit(HELICOPTER).orElseThrow();
	private static final MovementProfile PROFILE = CraftShape.of(TYPE).profile();
	private static final Vec3d MIDDLE = new Vec3d(7, 1, 8);
	private static final RunwayPlan PAD = new RunwayPlan(MIDDLE, MIDDLE, List.of(MIDDLE));
	private static final Strip STRIP = new Strip(new Vec3d(0, 64, 0), new Vec3d(0, 64, 0));
	private static final AirDrop.Ground FLAT = (x, z) -> OptionalDouble.of(64);
	private static final int LONGEST = 6000;
	private static final long NOON = 6000;
	private static final long MIDNIGHT = 18_000;
	private static final int STEP = 20;

	private final AirScene scene = new AirScene(PAD);
	private CraftMotion motion = CraftMotion.at(STRIP.start(), 0);

	private record Land(DoubleBinaryOperator heights) implements MotionGround {
		@Override
		public double height(double x, double z) {
			return heights.applyAsDouble(x, z);
		}

		@Override
		public double waterDepth(double x, double z) {
			return 0;
		}

		@Override
		public boolean ready(int chunkX, int chunkZ) {
			return true;
		}
	}

	private static final Land PLAIN = new Land((x, z) -> 64);

	private Mission fly(Mission mission, MotionGround ground) {
		Mission now = mission.now(HoverFlight.next(mission, motion, STRIP, ground));
		motion = new HoverMovement().step(motion, HoverFlight.steer(now, motion, STRIP, ground), PROFILE, ground);
		return now;
	}

	private static Mission mission(Kind kind, Vec3d target) {
		return new Mission(kind, AirScene.FIELD, 1, target, Manoeuvre.TAKE_OFF, 0, 0);
	}

	private Army army(String unit, Vec3d place) {
		Army army = Armies.create(scene.state, scene.own.id, "Army");
		army.homeVillageId = scene.home.id;
		army.supplyDays = 1;
		Squad squad = Armies.addSquad(scene.state, army, unit, place);
		scene.home.citizens.stream().filter(Citizen::civilianAdult).filter(c -> c.job != Job.STAFF).limit(10).toList()
			.forEach(c -> Armies.enlist(scene.state, squad.id, new SoldierId(scene.home.id, c.id), unit).orElseThrow());
		squad.members.forEach(soldier -> {
			soldier.position = place;
			soldier.combat = AirScene.CATALOG.combat(unit);
		});
		return army;
	}

	@Test
	void helicopterStaysInTheAir() {
		Mission mission = mission(Kind.SUPPORT, new Vec3d(400, 64, 0));
		for (int i = 0; i < LONGEST && mission.manoeuvre() != Manoeuvre.ATTACK_RUN; i++) {
			mission = fly(mission, PLAIN);
		}
		assertEquals(Manoeuvre.ATTACK_RUN, mission.manoeuvre());
		for (int i = 0; i < 100; i++) {
			mission = fly(mission, PLAIN);
		}
		Vec3d place = motion.position();
		for (int i = 0; i < 400; i++) {
			mission = fly(mission, PLAIN);
		}
		assertEquals(0, motion.speed(), 0.001);
		assertEquals(0, motion.position().subtract(place).length(), 0.5);
		assertTrue(motion.position().y() - 64 > 10, "height " + motion.position().y());
	}

	@Test
	void helicopterFliesOverAHillAndLandsOnItsPad() {
		Land hill = new Land((x, z) -> x > 150 && x < 250 ? 110 : 64);
		Mission mission = mission(Kind.SUPPORT, new Vec3d(450, 64, 0));
		for (int i = 0; i < LONGEST && mission.manoeuvre() != Manoeuvre.ATTACK_RUN; i++) {
			mission = fly(mission, hill);
			assertTrue(motion.position().y() >= hill.height(motion.position().x(), motion.position().z()));
		}
		assertEquals(Manoeuvre.ATTACK_RUN, mission.manoeuvre());
		mission = mission.now(Manoeuvre.RETURN);
		for (int i = 0; i < LONGEST && !Flight.hasLanded(mission.manoeuvre(), motion, hill); i++) {
			mission = fly(mission, hill);
		}
		assertTrue(Flight.hasLanded(mission.manoeuvre(), motion, hill), mission.manoeuvre() + " " + motion);
		assertEquals(0, motion.position().subtract(STRIP.start()).length(), 1);
	}

	@Test
	void helicopterLandsOnFlatGround() {
		AirDrop.Ground rough = (x, z) -> OptionalDouble.of(x > 10 ? 70 : 64 + Math.floorMod((int) Math.floor(x), 3) * 2);
		Vec3d place = HoverMovement.landing(rough, new Vec3d(0, 64, 0), TYPE).orElseThrow();
		assertEquals(70, place.y());
		assertTrue(place.x() > 14);
	}

	@Test
	void helicopterDoesNotLandOnATreeOrAnAlly() {
		AirDrop.Ground trees = (x, z) -> Math.abs(x) < 8 ? OptionalDouble.empty() : OptionalDouble.of(64);
		Vec3d place = HoverMovement.landing(trees, new Vec3d(0, 64, 0), TYPE).orElseThrow();
		assertTrue(Math.abs(place.x()) >= 12);
		assertTrue(HoverMovement.landing((x, z) -> OptionalDouble.empty(), place, TYPE).isEmpty());
		Vec3d army = new Vec3d(1500, 64, 0);
		army(RIFLEMAN, army);
		AirDrop.Ground free = LandingGround.of(scene.state, scene.own.id, FLAT);
		assertTrue(free.dry(army.x(), army.z()).isEmpty());
		assertTrue(HoverMovement.landing(free, army, TYPE).orElseThrow().subtract(army).horizontalLength() >= 4);
	}

	@Test
	void helicopterTakesASquadAway() {
		Craft craft = scene.craft(scene.own, HELICOPTER);
		Vec3d place = new Vec3d(1200, 64, 0);
		Army army = army(RIFLEMAN, place);
		assertEquals(Optional.empty(), AirDrop.pickUp(scene.state, AirScene.CATALOG, army, FLAT, scene.tick));
		boolean wasAboard = false;
		for (int i = 0; i < LONGEST && craft.mission != null; i++) {
			scene.step();
			wasAboard |= army.isInTheAir();
		}
		assertNull(craft.mission);
		assertTrue(wasAboard);
		assertFalse(army.isInTheAir());
		Vec3d now = army.squads.getFirst().members.getFirst().position;
		assertTrue(Math.hypot(now.x() - scene.home.centre.x(), now.z()) < 100, "at " + now);
		assertEquals(10, army.squads.getFirst().members.size());
	}

	@Test
	void helicopterStaysBehindAHill() {
		AirScene.build(scene.target, 30, "civilizations:test_radar", Effects.NONE.with(Works.radar(20, 1500)));
		scene.target.poweredBuildings.add(30);
		double radar = scene.target.centre.x();
		Craft craft = scene.craft(scene.own, HELICOPTER);
		craft.mission = mission(Kind.SUPPORT, new Vec3d(radar, 64, 0)).now(Manoeuvre.CRUISE);
		craft.motion = CraftMotion.at(new Vec3d(radar - 400, 64 + HoverFlight.CRUISE_HEIGHT, 20), 0);
		AirDrop.Ground hill = (x, z) -> OptionalDouble.of(Math.abs(x - radar + 200) < 40 ? 100 : 64);
		Radar.step(scene.state, AirScene.CATALOG, Optional.of(hill), 1000);
		assertEquals(List.of(), Radar.contacts(scene.state, scene.enemy.id));
		Radar.step(scene.state, AirScene.CATALOG, Optional.of(FLAT), 1000);
		assertEquals(1, Radar.contacts(scene.state, scene.enemy.id).size());
	}

	@Test
	void brokenRotorMeansAFastLanding() {
		Craft craft = scene.inTheAir(scene.own, HELICOPTER, new Vec3d(1200, 64 + HoverFlight.CRUISE_HEIGHT, 0));
		Army army = army(RIFLEMAN, new Vec3d(1200, 64, 0));
		craft.mission = new Mission(Kind.PICK_UP, AirScene.FIELD, 0, new Vec3d(1200, 64, 0), Manoeuvre.CRUISE, 0, 1,
			new Drop(army.id, List.of(army.squads.getFirst().id), List.of()));
		AirDrop.step(scene.state, 20, STEP);
		assertTrue(army.isInTheAir());
		craft.partHealth.put(CraftParts.ENGINE, 0.0);
		assertTrue(Missions.falls(craft, TYPE));
		Missions.fallFrom(scene.state, craft, TYPE);
		AirDrop.step(scene.state, 40, STEP);
		assertTrue(scene.state.military.crafts.contains(craft));
		assertNull(craft.mission);
		assertEquals(64, craft.motion.position().y());
		assertFalse(army.isInTheAir());
		assertEquals(10, army.squads.getFirst().members.size());

		motion = new CraftMotion(new Vec3d(0, 90, 0), 0, 0, 0, PROFILE.maxSpeed());
		int ticks = 0;
		while (motion.position().y() > 64 && ticks < LONGEST) {
			motion = new HoverMovement().step(motion, HoverFlight.fall(motion), PROFILE, PLAIN);
			ticks++;
		}
		assertTrue(ticks < 100, "ticks " + ticks);
	}

	@Test
	void droneSeesAndDoesNotFight() {
		UnitType drone = AirScene.CATALOG.unit(DRONE).orElseThrow();
		assertTrue(drone.weapons().isEmpty());
		Vec3d place = new Vec3d(1200, 64, 0);
		Army army = army(RIFLEMAN, place);
		SoldierId seen = army.squads.getFirst().members.getFirst().id;
		assertFalse(statistics(seen).exact());
		scene.inTheAir(scene.enemy, DRONE, place.add(new Vec3d(40, 30, 0)));
		assertTrue(statistics(seen).exact());
		Craft own = scene.craft(scene.own, DRONE);
		assertEquals(Result.WRONG_AIRCRAFT, scene.give(own, Kind.PATROL));
		assertEquals(Result.WRONG_AIRCRAFT, scene.give(own, Kind.STRIKE));
	}

	private SquadSight.Statistics statistics(SoldierId seen) {
		return SquadSight.of(scene.state, AirScene.CATALOG, OptionalInt.of(scene.enemy.id), seen).orElseThrow();
	}

	@Test
	void droneReturnsWithoutARadio() {
		assertFalse(Radio.reaches(scene.state, scene.own.id, new Vec3d(0, 64, 0)));
		assertTrue(turnsBackEarly());
		AirScene.build(scene.home, 40, Radio.MAST, Effects.NONE);
		assertFalse(turnsBackEarly());
	}

	private boolean turnsBackEarly() {
		scene.state.military.crafts.clear();
		Craft drone = scene.craft(scene.own, DRONE);
		assertEquals(Result.GIVEN, Missions.give(scene.state, AirScene.CATALOG, drone, Kind.LOOK, scene.target, scene.tick));
		for (int i = 0; i < 10; i++) {
			scene.step();
		}
		return drone.mission == null || drone.mission.manoeuvre() == Manoeuvre.RETURN
			|| drone.mission.manoeuvre() == Manoeuvre.APPROACH;
	}

	@Test
	void specialForcesEnterATownAtNight() {
		assertFalse(isNoticed(SPECIAL_FORCES, MIDNIGHT));
		assertTrue(isNoticed(SPECIAL_FORCES, NOON));
		assertTrue(isNoticed(RIFLEMAN, MIDNIGHT));
	}

	private boolean isNoticed(String unit, long time) {
		scene.state.military.armies.clear();
		scene.home.citizens.forEach(citizen -> citizen.job = citizen.job == Job.SOLDIER ? Job.IDLE : citizen.job);
		scene.target.citizens.stream().filter(Citizen::civilianAdult).filter(citizen -> citizen.job != Job.STAFF).limit(5)
			.forEach(citizen -> citizen.job = Job.GUARD);
		army(unit, new Vec3d(scene.target.centre.x() + 60, 64, scene.target.centre.z()));
		Encounters.step(scene.state, new BattleRules(AirScene.CATALOG, Calibration.FIRST),
			new Garrison.Units("civilizations:swordsman", "civilizations:archer"), time / STEP);
		return scene.state.military.armies.stream().anyMatch(army -> army.garrison);
	}
}
