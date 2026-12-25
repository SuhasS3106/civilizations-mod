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
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.March.Way;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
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

	@Test
	void soldiersAboardAreNotLostWithoutASunkShip() {
		Army army = fleet(arden, sea(0), sea(2000));
		ship(army, arden, WARSHIP, 600);
		sail(60);
		List<Soldier> sailors = army.squads.getFirst().members;
		assertEquals(SAILORS, sailors.size());
	}
}
