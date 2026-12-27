package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;

class MissilesTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String SITE = "civilizations:guided_missile";
	private static final String FIGHTER = "civilizations:fighter";
	private static final double RANGE = 160;
	private static final double JET = 2;
	private static final Vec3d LAUNCHER = new Vec3d(0, 64, 0);
	private static final int POST = 31;
	private static final Works MISSILE_SITE = new Works(0, 0, SITE, Works.USUAL_COLUMN_HEALTH, List.of(),
		Optional.empty(), 10, 0);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom own = scene.kingdom("Own", 6);
	private final Kingdom enemy = scene.kingdom("Enemy", 6);
	private final Village home = scene.capital(own);

	private static boolean hits(IntFunction<Vec3d> path, boolean decoyed) {
		return MissileFlight.launch(LAUNCHER, path.apply(0), RANGE, decoyed).reaches(path);
	}

	private static Vec3d circle(int tick) {
		double angle = JET * tick / 60;
		return new Vec3d(60 * Math.sin(angle), 120, 60 * Math.cos(angle));
	}

	private static Vec3d headOnWithATurn(int tick) {
		int turnAt = 14;
		double forward = 100 - JET * Math.min(tick, turnAt);
		return new Vec3d(JET * Math.max(0, tick - turnAt), 64, forward);
	}

	private Craft site(boolean power) {
		Pos origin = new Pos(home.centre.x(), 64, home.centre.z());
		home.buildings.add(new Building(POST, "civilizations:missile_site", 1, origin, 0, Set.of(origin), 0, 0));
		home.buildingEffects.put(POST, Effects.NONE.with(MISSILE_SITE));
		if (power) {
			home.poweredBuildings.add(POST);
		}
		Citizen worker = home.citizens.getFirst();
		worker.job = Job.STAFF;
		worker.workplaceId = POST;
		Craft site = new Craft(state.military.newId(), "Site", SITE, own.id,
			CraftMotion.at(new Vec3d(origin.x(), 64, origin.z()), 0));
		site.homeVillageId = home.id;
		site.postId = POST;
		site.heavyAmmunition = 40;
		state.military.crafts.add(site);
		return site;
	}

	private Craft raider() {
		Vec3d place = new Vec3d(home.centre.x() + 60, 120, home.centre.z());
		Craft plane = new Craft(state.military.newId(), "Raider", FIGHTER, enemy.id, new CraftMotion(place, 0, 0, 0, 1.8));
		plane.mission = new Mission(Mission.Kind.STRIKE, 1, home.id, place, Manoeuvre.CRUISE, 0, 0);
		state.military.crafts.add(plane);
		Wars.declare(state, own, enemy, "test", 0);
		return plane;
	}

	private void track(Craft craft) {
		state.military.radarTracks.add(new Radar.Track(own.id, craft.id, craft.motion.position(), Domain.AIR, 0));
	}

	private void fireForAWhile() {
		for (long tick = 0; tick < 400; tick += 20) {
			AirFire.step(state, CATALOG, tick, 20);
		}
	}

	@Test
	void guidanceTurnsNoMoreThanTheLimit() {
		Vec3d turned = Guidance.turn(Vec3d.ZERO, new Vec3d(3, 0, 0), new Vec3d(-50, 0, 0), 0.1);
		assertEquals(3, turned.length(), 1e-9);
		assertEquals(Math.cos(0.1), turned.normalize().x(), 1e-9);
		assertEquals(new Vec3d(0, 0, 3), Guidance.turn(Vec3d.ZERO, new Vec3d(0, 0, 3), new Vec3d(0, 0, 9), 0.1));
	}

	private static MissileFlight afterOneSecond(Vec3d carried) {
		Vec3d target = new Vec3d(0, 64, 900);
		MissileFlight flight = MissileFlight.launchByAPlayer(LAUNCHER, target, 900, false, carried);
		for (int tick = 0; tick < 20; tick++) {
			flight = flight.next(Optional.of(target));
		}
		return flight;
	}

	@Test
	void missileOfAPlayerGetsTo120BlocksEachSecond() {
		assertEquals(120, afterOneSecond(Vec3d.ZERO).speed().length() * 20, 1e-6);
	}

	@Test
	void missileOfAPlayerAddsTheSpeedOfItsCraft() {
		assertEquals(120 + JET * 20, afterOneSecond(new Vec3d(0, 0, JET)).speed().length() * 20, 1e-6);
		assertEquals(120, afterOneSecond(new Vec3d(0, 0, -JET)).speed().length() * 20, 1e-6);
	}

	@Test
	void missileFollowsAJet() {
		assertTrue(hits(MissilesTest::circle, false));
		assertTrue(hits(tick -> new Vec3d(-40 + JET * tick, 110, 60), false));
	}

	@Test
	void hardTurnCanEscape() {
		assertTrue(hits(tick -> new Vec3d(0, 64, 100 - JET * tick), false));
		assertFalse(hits(MissilesTest::headOnWithATurn, false));
	}

	@Test
	void decoyTakesTheMissile() {
		assertFalse(hits(MissilesTest::circle, true));
	}

	@Test
	void lostTargetMeansNoGroundHit() {
		MissileFlight flight = MissileFlight.launch(new Vec3d(0, 100, 0), new Vec3d(80, 64, 0), RANGE, false);
		flight = flight.next(Optional.of(new Vec3d(80, 64, 0)));
		double height = flight.place().y();
		while (!flight.isOver()) {
			flight = flight.next(Optional.empty());
			assertTrue(flight.lost());
			assertTrue(flight.place().y() > height);
			assertFalse(flight.hits(flight.place()));
		}
	}

	@Test
	void siteNeedsARadarContact() {
		Craft site = site(true);
		Craft raider = raider();
		fireForAWhile();
		assertEquals(40, site.heavyAmmunition);
		track(raider);
		fireForAWhile();
		assertTrue(site.heavyAmmunition < 40);
		assertFalse(state.military.crafts.contains(raider));
	}

	@Test
	void siteWithoutElectricityDoesNotFire() {
		Craft site = site(false);
		track(raider());
		fireForAWhile();
		assertEquals(40, site.heavyAmmunition);
	}

	@Test
	void areaWithBodiesFliesTheMissileItself() {
		Craft site = site(true);
		Craft raider = raider();
		track(raider);
		site.bodied = true;
		raider.bodied = true;
		fireForAWhile();
		assertEquals(40, site.heavyAmmunition);
	}
}
