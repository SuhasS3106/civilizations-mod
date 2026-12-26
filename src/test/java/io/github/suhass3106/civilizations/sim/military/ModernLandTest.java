package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Leg;
import io.github.suhass3106.civilizations.sim.military.march.March.Way;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchScene;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModernLandTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final BattleRules RULES = new BattleRules(CATALOG, Calibration.FIRST);
	private static final String CARRIER = "civilizations:infantry_carrier";
	private static final String INFANTRY = "civilizations:mechanised_infantry";
	private static final String TANK = "civilizations:tank";
	private static final String BATTLE_TANK = "civilizations:battle_tank";
	private static final int STEP = 20;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom own = scene.kingdom("Own", 60);
	private final Kingdom enemy = scene.kingdom("Enemy", 60);
	private long tick;

	private Squad add(Army army, Kingdom kingdom, String unit, int soldiers, Vec3d place) {
		Squad squad = scene.squad(kingdom, soldiers);
		state.military.armies.remove(state.military.armies.getLast());
		squad.unitId = unit;
		squad.members.forEach(soldier -> {
			soldier.unitId = unit;
			soldier.position = place;
			soldier.combat = CATALOG.combat(unit);
		});
		army.squads.add(squad);
		return squad;
	}

	private Craft vehicle(Army army, Kingdom kingdom, String unit, Vec3d place) {
		UnitType type = CATALOG.unit(unit).orElseThrow();
		Squad crew = add(army, kingdom, unit, type.crew().seats().size(), place);
		Craft craft = new Craft(state.military.newId(), unit, unit, kingdom.id, CraftMotion.at(place, 0));
		craft.fuel = type.supply().tank();
		craft.heavyAmmunition = 40;
		state.military.crafts.add(craft);
		crew.members.forEach(soldier -> Crew.board(state, CATALOG, craft.id, soldier.id));
		assertTrue(crew.crafts.contains(craft.id));
		return craft;
	}

	private Army army(Kingdom kingdom) {
		scene.squad(kingdom, 1);
		Army army = state.military.armies.getLast();
		army.squads.clear();
		army.homeVillageId = kingdom.capitalId;
		army.supplyDays = 5;
		return army;
	}

	private void step(int times) {
		for (int i = 0; i < times; i++) {
			tick += STEP;
			state.lastTick = tick;
			ArmyLife.step(state, RULES, tick, STEP);
		}
	}

	@Test
	void carrierProtectsItsSoldiers() {
		Army army = army(own);
		Vec3d start = new Vec3d(0, 64, 0);
		Craft carrier = vehicle(army, own, CARRIER, start);
		Squad infantry = add(army, own, INFANTRY, 10, start);
		army.march = new March(start, List.of(new Leg(new Vec3d(2000, 64, 0), 1, Way.LAND)), 0);
		step(1);
		assertTrue(infantry.rides);
		assertFalse(army.isInTheAir());
		step(20);
		double foot = CATALOG.unit(INFANTRY).orElseThrow().movement().speed() * STEP * 21;
		assertTrue(carrier.motion.position().x() > foot * 1.3, "way " + carrier.motion.position().x());
		assertEquals(carrier.motion.position(), infantry.members.getFirst().position);
	}

	@Test
	void soldiersLeaveTheCarrierUnderFire() {
		Army army = army(own);
		Vec3d start = new Vec3d(0, 64, 0);
		vehicle(army, own, CARRIER, start);
		Squad infantry = add(army, own, INFANTRY, 10, start);
		army.march = new March(start, List.of(new Leg(new Vec3d(2000, 64, 0), 1, Way.LAND)), 0);
		step(1);
		assertTrue(infantry.rides);
		Army other = army(enemy);
		add(other, enemy, INFANTRY, 10, new Vec3d(40, 64, 0));
		Wars.declare(state, own, enemy, "test", 0);
		io.github.suhass3106.civilizations.sim.military.battle.Battles.start(state, RULES, army, other, start, 1);
		step(1);
		assertFalse(infantry.rides);
		assertEquals(10, infantry.members.stream().map(soldier -> soldier.position).distinct().count());
	}

	@Test
	void soldiersWalkWhenTheCarrierIsLost() {
		Army army = army(own);
		Vec3d start = new Vec3d(0, 64, 0);
		Craft carrier = vehicle(army, own, CARRIER, start);
		Squad infantry = add(army, own, INFANTRY, 10, start);
		army.march = new March(start, List.of(new Leg(new Vec3d(2000, 64, 0), 1, Way.LAND)), 0);
		step(1);
		state.military.crafts.remove(carrier);
		step(1);
		assertFalse(infantry.rides);
		assertEquals(10, infantry.members.size());
	}

	@Test
	void oldTankUpgradesToABattleTank() {
		Village home = scene.capital(own);
		Vec3d place = new Vec3d(home.centre.x(), 64, home.centre.z());
		home.buildRadius = 80;
		home.buildings.add(new Building(900, "civilizations:vehicle_works", 1, home.centre, 0, Set.of(), 0, 0));
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.STEEL, 500);
		home.stockpile.add(Goods.METAL, 500);
		home.stockpile.add(Goods.ELECTRONICS, 20);
		state.military.research.computeIfAbsent(own.id, id -> new ResearchState()).finished.add("battle_tanks");
		Army army = army(own);
		Craft tank = vehicle(army, own, TANK, place);
		Squad crew = army.squads.getFirst();
		assertEquals(Upgrades.Result.STARTED, Upgrades.order(state, ResearchScene.TREE, CATALOG, crew.id));
		assertEquals(12, home.stockpile.count(Goods.ELECTRONICS));
		assertEquals(450, home.stockpile.count(Goods.STEEL));
		Upgrades.step(state, CATALOG, Upgrades.DURATION);
		assertEquals(BATTLE_TANK, tank.typeId);
		assertEquals(BATTLE_TANK, crew.unitId);
	}

	@Test
	void battleTankIsFasterAndItsGunTurnsAllAround() {
		UnitType old = CATALOG.unit(TANK).orElseThrow();
		UnitType tank = CATALOG.unit(BATTLE_TANK).orElseThrow();
		assertFalse(CATALOG.weapon(tank.weapons().getFirst()).orElseThrow().aim().fromTheSides());
		assertTrue(tank.movement().speed() > old.movement().speed());
	}

	@Test
	void assaultRifleIsInTheGunTable() {
		var rifle = CATALOG.weapon("civilizations:assault_rifle").orElseThrow();
		assertEquals(80, rifle.reach());
		assertEquals(30, rifle.gun().orElseThrow().shots());
		assertTrue(CATALOG.unit(INFANTRY).orElseThrow().weapons().contains(rifle.id()));
	}
}
