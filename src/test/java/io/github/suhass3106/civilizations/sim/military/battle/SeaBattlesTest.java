package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirFire;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.March.Way;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SeaBattlesTest {
	private static final String WARSHIP = "civilizations:sailing_warship";
	private static final String COG = "civilizations:cog";
	private static final int SAILORS = 6;
	private static final int HOUR = 3600;
	private static final BattleRules RULES = new BattleRules(TestCatalogs.real(), Calibration.FIRST);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 80);
	private final Kingdom brenn = scene.kingdom("Brenn", 80);
	private long step;

	@BeforeEach
	void war() {
		Wars.declare(state, arden, brenn, "test", 0);
	}

	private Army fleet(Kingdom kingdom, Vec3d from, Vec3d to) {
		scene.squad(kingdom, 1);
		Army army = state.military.armies.getLast();
		army.squads.clear();
		army.march = new March(from, List.of(new Leg(to, 1, Way.SHIP)), 0);
		return army;
	}

	private Craft ship(Army army, Kingdom kingdom, String unit, int ammunition) {
		Squad squad = scene.squad(kingdom, SAILORS);
		state.military.armies.remove(state.military.armies.getLast());
		squad.unitId = unit;
		squad.members.forEach(soldier -> soldier.unitId = unit);
		army.squads.add(squad);
		Craft ship = new Craft(state.military.newId(), unit, unit, kingdom.id, CraftMotion.at(army.march.start(), 0));
		ship.heavyAmmunition = ammunition;
		state.military.crafts.add(ship);
		squad.members.forEach(soldier -> {
			soldier.position = army.march.start();
			Crew.board(state, RULES.catalog(), ship.id, soldier.id);
		});
		assertTrue(squad.crafts.contains(ship.id));
		return ship;
	}

	private void sail(int seconds) {
		for (int i = 0; i < seconds; i++) {
			step++;
			state.lastTick = step * FarBattle.STEP_TICKS;
			Marches.advance(state, RULES.catalog(), FarBattle.STEP_TICKS);
			io.github.suhass3106.civilizations.sim.military.craft.CraftLife.step(state, RULES.catalog(),
				FarBattle.STEP_TICKS);
			SeaBattles.step(state, RULES, step);
		}
	}

	private static Vec3d sea(double x) {
		return new Vec3d(x, 63, 0);
	}

	@Test
	void twoWarshipsFightUntilOneIsBeaten() {
		Craft own = ship(fleet(arden, sea(0), sea(2000)), arden, WARSHIP, 600);
		Craft enemy = ship(fleet(brenn, sea(400), sea(-2000)), brenn, WARSHIP, 600);
		sail(HOUR);
		assertTrue(isBeaten(own) || isBeaten(enemy));
	}

	@Test
	void shipWithSlowGunsTurnsAndFiresItsOtherSide() {
		WeaponType slow = sideGun("civilizations:ship_cannon");
		assertTrue(SeaBattles.interval(slow) < slow.meanInterval());
		assertTrue(2 * SeaBattles.interval(slow) >= slow.meanInterval());
	}

	@Test
	void shipWithFastGunsDoesNotTurnForItsOtherSide() {
		WeaponType fast = sideGun("civilizations:ship_gun");
		assertEquals(fast.meanInterval(), SeaBattles.interval(fast));
	}

	@Test
	void shotCanDamageAShipMoreThanOnce() {
		assertEquals(2, SeaBattles.hits(1.25, 0.2));
		assertEquals(1, SeaBattles.hits(1.25, 0.3));
		assertEquals(1, SeaBattles.hits(0.6, 0.5));
		assertEquals(0, SeaBattles.hits(0.6, 0.7));
	}

	private static WeaponType sideGun(String id) {
		WeaponType gun = RULES.catalog().weapon(id).orElseThrow();
		assertTrue(gun.aim().fromTheSides());
		return gun;
	}

	private boolean isBeaten(Craft craft) {
		return !state.military.crafts.contains(craft) || !SeaBattles.isArmed(state, RULES.catalog(), craft);
	}

	@Test
	void transportWaitsForItsProtection() {
		Army convoy = fleet(arden, sea(0), sea(2000));
		ship(convoy, arden, WARSHIP, 600);
		Craft transport = ship(convoy, arden, COG, 0);
		Craft enemy = ship(fleet(brenn, sea(400), sea(-2000)), brenn, WARSHIP, 6);
		while (!SeaBattles.isFighting(state, RULES.catalog(), convoy) && step < HOUR) {
			sail(1);
		}
		double place = transport.motion.position().x();
		sail(5);
		assertEquals(place, transport.motion.position().x(), 1e-6);
		enemy.heavyAmmunition = 0;
		sail(20);
		assertTrue(transport.motion.position().x() > place + 50, "the fleet goes on");
	}

	@Test
	void transportWithoutProtectionDoesNotStop() {
		Army convoy = fleet(arden, sea(0), sea(2000));
		Craft transport = ship(convoy, arden, COG, 0);
		ship(fleet(brenn, sea(100), sea(-2000)), brenn, WARSHIP, 0);
		sail(10);
		assertTrue(transport.motion.position().x() > 30);
	}

	@Test
	void sunkShipLosesItsPassengers() {
		Army convoy = fleet(arden, sea(0), sea(2000));
		Craft transport = ship(convoy, arden, COG, 0);
		Squad guests = scene.squad(arden, 12);
		state.military.armies.remove(state.military.armies.getLast());
		convoy.squads.add(guests);
		int[] turn = {0};
		SeaBattles.sink(state, RULES.catalog(), transport, () -> turn[0]++ % 2 == 0);
		assertFalse(state.military.crafts.contains(transport));
		assertEquals(6, guests.members.stream().filter(soldier -> soldier.state == SoldierState.READY).count());
	}

	@Test
	void warshipStopsBeforeACannonPost() {
		Army army = fleet(arden, sea(0), sea(2000));
		Craft ship = ship(army, arden, WARSHIP, 600);
		Craft post = new Craft(state.military.newId(), "Post", "civilizations:cannon", brenn.id,
			CraftMotion.at(sea(300), 0));
		post.homeVillageId = brenn.capitalId;
		post.postId = 900;
		post.heavyAmmunition = 40;
		state.military.crafts.add(post);
		man(post);
		double farthest = 0;
		for (int i = 0; i < HOUR && !isBeaten(post) && !isBeaten(ship); i++) {
			farthest = Math.max(farthest, ship.motion.position().x());
			sail(1);
		}
		assertTrue(farthest > 200 && farthest < 250, "the ship stops at " + farthest);
	}

	private void man(Craft post) {
		var village = scene.capital(brenn);
		village.buildings.add(new io.github.suhass3106.civilizations.sim.Building(900, "civilizations:cannon_post", 1,
			new Pos(300, 63, 0), 0, java.util.Set.of(new Pos(300, 63, 0)), 0, 2));
		village.buildingEffects.put(900, new io.github.suhass3106.civilizations.sim.construction.Effects(0, 2, 0, 0, false, 0)
			.with(io.github.suhass3106.civilizations.sim.construction.Works.post(post.typeId)));
		var worker = village.citizens.stream()
			.filter(io.github.suhass3106.civilizations.sim.Citizen::civilianAdult).findFirst().orElseThrow();
		worker.job = io.github.suhass3106.civilizations.sim.Job.STAFF;
		worker.workplaceId = 900;
		assertTrue(io.github.suhass3106.civilizations.sim.military.siege.Posts.isManned(state, post));
	}

	@Test
	void warshipBombardsATownInAWar() {
		var town = scene.capital(brenn);
		town.buildings.add(new io.github.suhass3106.civilizations.sim.Building(901, "civilizations:house", 1,
			new Pos(town.centre.x(), 64, town.centre.z()), 0,
			java.util.Set.of(new Pos(town.centre.x(), 64, town.centre.z())), 0, 0));
		Vec3d coast = new Vec3d(town.centre.x() + 40, 63, town.centre.z());
		Army army = fleet(arden, coast, coast.add(new Vec3d(1, 0, 0)));
		Craft ship = ship(army, arden, WARSHIP, 60);
		io.github.suhass3106.civilizations.sim.military.siege.Bombardment.daily(state, RULES.catalog());
		assertTrue(ship.heavyAmmunition < 60);
		assertFalse(state.military.records.siegeDamage.structures.isEmpty());
	}

	private static final String DESTROYER = "civilizations:missile_destroyer";
	private static final String SUBMARINE = "civilizations:modern_submarine";

	@Test
	void destroyerProtectsTheFleetAgainstMissiles() {
		Army convoy = fleet(arden, sea(0), sea(2000));
		Craft transport = ship(convoy, arden, COG, 0);
		assertEquals(1, AirFire.chanceOfAMissile(state, RULES.catalog(), transport));
		ship(convoy, arden, DESTROYER, 100);
		assertEquals(0.4, AirFire.chanceOfAMissile(state, RULES.catalog(), transport), 1e-9);
		transport.motion = CraftMotion.at(sea(500), 0);
		assertEquals(1, AirFire.chanceOfAMissile(state, RULES.catalog(), transport));
	}

	@Test
	void modernSubmarineFiresAMissileAndIsSeenAfterIt() {
		Craft submarine = ship(fleet(arden, sea(0), sea(2000)), arden, SUBMARINE, 100);
		Craft enemy = ship(fleet(brenn, sea(400), sea(-2000)), brenn, WARSHIP, 0);
		assertFalse(SeaSight.sees(state, RULES.catalog(), brenn.id,
			submarine));
		for (int i = 0; i < HOUR && submarine.heavyAmmunition == 100; i++) {
			sail(1);
		}
		double distance = submarine.motion.position().subtract(enemy.motion.position()).horizontalLength();
		assertTrue(submarine.heavyAmmunition < 100 && distance > 48, "distance " + distance);
		assertTrue(SeaSight.sees(state, RULES.catalog(), brenn.id,
			submarine));
	}

	@Test
	void fleetStaysTogether() {
		Army army = fleet(arden, sea(0), sea(2000));
		Craft destroyer = ship(army, arden, DESTROYER, 100);
		Craft submarine = ship(army, arden, SUBMARINE, 100);
		sail(120);
		assertTrue(destroyer.motion.position().x() > 100);
		assertTrue(destroyer.motion.position().subtract(submarine.motion.position()).horizontalLength() < 60);
	}

	@Test
	void soldiersAboardAreNotLostWithoutASunkShip() {
		Army army = fleet(arden, sea(0), sea(2000));
		ship(army, arden, WARSHIP, 600);
		sail(60);
		List<Soldier> sailors = army.squads.getFirst().members;
		assertEquals(SAILORS, sailors.size());
	}

	@Test
	void shortRangeWeaponDoesNotFireBeyondItsReach() {
		String destroyer = "civilizations:destroyer";
		Craft first = ship(fleet(arden, sea(0), sea(0)), arden, destroyer, 600);
		ship(fleet(brenn, sea(90), sea(90)), brenn, destroyer, 600);
		for (int i = 0; i < 12; i++) {
			step++;
			state.lastTick = step * FarBattle.STEP_TICKS;
			SeaBattles.step(state, RULES, step);
		}
		assertEquals(596, first.heavyAmmunition);
	}
}
