package io.github.suhass3106.civilizations.sim.military.tactic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyLife;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.Encounters;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.TestSea;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing.Phase;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

class LandingTest {
	private static final BattleRules RULES = BattleScene.RULES;
	private static final MilitaryCatalog CATALOG = RULES.catalog();
	private static final String RIFLEMAN = "civilizations:rifleman";
	private static final String TANK = "civilizations:tank";
	private static final String CRUISER = "civilizations:cruiser";
	private static final String TRANSPORT = "civilizations:landing_ship";
	private static final TestSea TWO_COASTS = new TestSea((x, z) -> x > 1400 && x < 1800 ? 40 : 70);
	private static final TestSea ONE_COAST = new TestSea((x, z) -> x > 1400 ? 40 : 70);
	private static final Vec3d START = new Vec3d(1360, 71, 8);
	private static final Vec3d SHIP = new Vec3d(1430, 63, 8);
	private static final int STEP = 20;
	private static final int MOST_STEPS = 6000;

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 200);
	private final Kingdom brenn = scene.kingdom("Brenn", 200);
	private final Village target = scene.capital(brenn);
	private final Army army = Armies.create(state, arden.id, "Landing");
	private long step;

	LandingTest() {
		Wars.declare(state, arden, brenn, "test", 0);
		infantry(army, 24, START);
		ship(CRUISER, SHIP, 40);
		ship(TRANSPORT, SHIP.add(new Vec3d(8, 0, 0)), 0);
	}

	private Squad squad(Army owner, String unit, int soldiers, Vec3d place) {
		Squad squad = Armies.addSquad(state, owner, unit, place);
		Village home = scene.capital(owner.kingdomId == arden.id ? arden : brenn);
		for (Citizen citizen : home.citizens.stream().filter(Citizen::civilianAdult).limit(soldiers).toList()) {
			Soldier soldier = Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), unit).orElseThrow();
			soldier.position = place;
			soldier.ammunition = 200;
		}
		return squad;
	}

	private void infantry(Army owner, int soldiers, Vec3d place) {
		for (int left = soldiers; left > 0; left -= Squad.MAX_SOLDIERS) {
			squad(owner, RIFLEMAN, Math.min(left, Squad.MAX_SOLDIERS), place);
		}
	}

	private Craft craft(String unit, Vec3d place, int shells) {
		UnitType type = CATALOG.unit(unit).orElseThrow();
		Craft craft = new Craft(state.military.newId(), unit, unit, arden.id, CraftMotion.at(place, 0));
		craft.heavyAmmunition = shells;
		craft.fuel = type.supply().tank();
		state.military.crafts.add(craft);
		return craft;
	}

	private Craft ship(String unit, Vec3d place, int shells) {
		squad(army, unit, CATALOG.unit(unit).orElseThrow().crew().seats().size(), START);
		return craft(unit, place, shells);
	}

	private Craft tank() {
		Craft tank = craft(TANK, START, 40);
		squad(army, TANK, 3, START).members.forEach(soldier -> Crew.board(state, CATALOG, tank.id, soldier.id));
		return tank;
	}

	private Army defenders(int soldiers, Vec3d place) {
		Army defenders = Armies.create(state, brenn.id, "Defenders");
		infantry(defenders, soldiers, place);
		return defenders;
	}

	private Landing plan() {
		return Landing.plan(state, CATALOG, TWO_COASTS, army.id, target).orElseThrow();
	}

	private void start() {
		assertEquals(Optional.empty(), Landings.begin(state, CATALOG, army.id, Optional.of(plan())));
	}

	private void step() {
		step++;
		state.lastTick = step * STEP;
		Landings.step(state, RULES, RoutePlanner.STRAIGHT, state.lastTick, STEP);
		ArmyLife.step(state, RULES, state.lastTick, STEP);
		SeaBattles.step(state, RULES, step);
		Encounters.step(state, RULES, CATALOG.era(EraType.START).garrison(), step);
		Battles.advance(state, RULES, step);
	}

	private void runUntil(BooleanSupplier isDone) {
		for (int i = 0; i < MOST_STEPS && !isDone.getAsBoolean(); i++) {
			step();
		}
		assertTrue(isDone.getAsBoolean(), "the landing stops at " + army.landing + " with the march " + army.march);
	}

	private boolean isIn(Phase phase) {
		return army.landing != null && army.landing.phase() == phase;
	}

	private static double distance(Vec3d first, Vec3d second) {
		return first.subtract(second).horizontalLength();
	}

	private static List<Soldier> soldiers(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
	}

	@Test
	void beachIsFarFromABattery() {
		LandingSearch search = LandingSearch.of(state, CATALOG, army.id, target).orElseThrow();
		Vec3d best = search.find(TWO_COASTS).orElseThrow().beach().shore();
		ShoreThreats.Battery battery = new ShoreThreats.Battery(best, 120);
		LandingSearch withABattery = new LandingSearch(search.villageId(), search.target(), search.from(), search.deck(),
			search.depth(), search.costs(), search.strength(), new ShoreThreats(List.of(battery), List.of()), search.tick());
		Vec3d other = withABattery.find(TWO_COASTS).orElseThrow().beach().shore();
		assertTrue(distance(best, other) > 120, "the beach " + other + " is near the battery at " + best);
	}

	@Test
	void beachWithDefendersGetsALowScore() {
		Vec3d shore = new Vec3d(1802, 71, 0);
		Vec3d ship = new Vec3d(1790, 63, 0);
		List<ShoreThreats.Defender> soldiers = new ArrayList<>();
		double empty = new ShoreThreats(List.of(), soldiers).score(ship, shore, 24);
		for (int i = 0; i < 12; i++) {
			soldiers.add(new ShoreThreats.Defender(shore.add(new Vec3d(i, 0, 5)), 1));
		}
		double defended = new ShoreThreats(List.of(), soldiers).score(ship, shore, 24);
		assertTrue(defended < empty - 0.2, defended + " is not much less than " + empty);
	}

	@Test
	void anArmyDoesNotKnowTheEnemiesFarFromIt() {
		defenders(12, new Vec3d(1802, 71, 0));
		assertEquals(List.of(), ShoreThreats.known(state, CATALOG, arden.id).soldiers());
	}

	@Test
	void shipsBombardBeforeTheLanding() {
		start();
		Army enemies = defenders(12, army.landing.beach().shore());
		runUntil(() -> isIn(Phase.BOMBARD));
		assertTrue(army.isAboard());
		Craft cruiser = state.military.crafts.getFirst();
		int shells = cruiser.heavyAmmunition;
		runUntil(() -> !isIn(Phase.BOMBARD));
		assertTrue(cruiser.heavyAmmunition < shells, "the cruiser fires no shell");
		assertTrue(soldiers(enemies).stream().anyMatch(soldier -> soldier.healthPart < 1), "no shell hits a defender");
	}

	@Test
	void tanksLandAfterSoldiers() {
		Craft tank = tank();
		start();
		runUntil(() -> isIn(Phase.UNLOAD));
		Vec3d shore = army.landing.beach().shore();
		step();
		assertTrue(tank.stowed, "the tank is on the beach at the start");
		assertTrue(distance(army.squads.getFirst().members.getFirst().position, shore) < 20);
		long landed = state.lastTick;
		runUntil(() -> isIn(Phase.CAMP));
		step();
		assertFalse(tank.stowed);
		assertTrue(distance(tank.motion.position(), shore) < 20, "the tank is at " + tank.motion.position());
		assertTrue(state.lastTick - landed >= Landings.VEHICLES_LATER);
	}

	@Test
	void armyMakesACampAfterTheLanding() {
		start();
		runUntil(() -> isIn(Phase.CAMP));
		assertNull(army.march);
		assertTrue(army.supplyDays > Landing.STORES_OF_THE_SHIPS, "the ships give no stores");
		Vec3d shore = army.landing.beach().shore();
		assertTrue(soldiers(army).stream().allMatch(soldier -> distance(soldier.position, shore) < 40));
	}

	@Test
	void lostBeachSelectsTheSecondBeach() {
		start();
		Vec3d first = army.landing.beach().shore();
		defenders(120, first);
		runUntil(() -> army.landing.current() == 1);
		assertEquals(Phase.SCOUT, army.landing.phase());
		assertTrue(army.isAboard());
		runUntil(() -> isIn(Phase.CAMP));
		assertTrue(distance(army.landing.beach().shore(), first) >= 64);
	}

	@Test
	void noBeachGivesAReason() {
		Optional<Landing> none = Landing.plan(state, CATALOG, ONE_COAST, army.id, target);
		assertEquals(Optional.empty(), none);
		assertEquals(Optional.of(Landings.NO_BEACH), Landings.begin(state, CATALOG, army.id, none));
		assertEquals(SquadReport.cannot(Landings.NO_BEACH), army.squads.getFirst().report);
		assertNull(army.landing);
	}

	@Test
	void armyWithoutSupplyReturnsToTheShips() {
		start();
		runUntil(() -> isIn(Phase.CAMP));
		army.supplyDays = 0;
		runUntil(() -> isIn(Phase.BACK));
		runUntil(() -> army.landing == null);
		assertTrue(soldiers(army).stream().allMatch(soldier -> distance(soldier.position, START) < 40),
			"the army is at " + Battles.middle(soldiers(army)));
	}

	@Test
	void aPeaceSendsTheArmyHome() {
		start();
		runUntil(() -> isIn(Phase.CAMP));
		state.military.wars.clear();
		runUntil(() -> army.landing == null);
		assertTrue(distance(Battles.middle(soldiers(army)).orElseThrow(), START) < 40);
	}

	@Test
	void landingWorksFarFromAPlayer() {
		tank();
		start();
		Army enemies = defenders(12, army.landing.beach().shore());
		runUntil(() -> isIn(Phase.CAMP) && Battles.battleOf(state, army.id).isEmpty());
		long standing = soldiers(enemies).stream().filter(soldier -> soldier.state == SoldierState.READY).count();
		assertTrue(standing < 12, "the defenders lose nobody");
		assertTrue(state.military.armies.contains(army));
	}
}
