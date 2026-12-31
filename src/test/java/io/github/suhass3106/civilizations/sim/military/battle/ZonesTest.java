package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest.Target;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.nio.file.Path;
import java.util.Map;
import java.util.OptionalInt;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class ZonesTest {
	private static final String RIFLEMAN = "civilizations:rifleman";
	private static final String CANNON = "civilizations:cannon";
	private static final String CRUISER = "civilizations:cruiser";
	private static final String BOMBER = "civilizations:bomber";
	private static final String ANTI_AIR = "civilizations:anti_air_gun";
	private static final double MOST_MILLIS = 0.2;
	private static final int WARM_UP = 400;
	private static final Path PLAN =
		Path.of("src/main/resources/data/civilizations/civ_strategy/bombard_then_attack.json");

	private final BattleScene scene = new BattleScene();
	private final Kingdom ownKing = scene.scene.kingdom("Own", 200);
	private final Kingdom enemyKing = scene.scene.kingdom("Enemy", 200);
	private Army own = scene.army(ownKing, RIFLEMAN, 12);
	private Army enemy = scene.army(enemyKing, RIFLEMAN, 12);
	private Battle battle;

	ZonesTest() {
		Wars.declare(scene.state, ownKing, enemyKing, "test", 0);
	}

	private void fight() {
		battle = scene.battle(own, enemy, 0);
		scene.order(own, Order.HOLD);
		scene.order(enemy, Order.HOLD);
	}

	private void steps(int steps) {
		for (int step = 1; step <= steps; step++) {
			FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(), BattleScene.RULES.calibration(), step);
		}
	}

	private Craft craft(Squad squad) {
		return scene.state.military.crafts.stream().filter(craft -> squad.crafts.contains(craft.id)).findFirst()
			.orElseThrow();
	}

	private Craft ship(double east) {
		Craft ship = craft(scene.craft(own, CRUISER, 40));
		ship.motion = CraftMotion.at(ArmyScene.PLACE.add(new Vec3d(east, 0, 0)), 0);
		return ship;
	}

	private Craft bomber(Target target) {
		Craft bomber = new Craft(scene.state.military.newId(), BOMBER, BOMBER, ownKing.id,
			CraftMotion.at(ArmyScene.PLACE.add(new Vec3d(0, 90, 0)), 0));
		bomber.heavyAmmunition = 400;
		bomber.mission = new Mission(Mission.Kind.SUPPORT, 1, 1, ArmyScene.PLACE, Manoeuvre.CRUISE, 0, 0);
		scene.state.military.crafts.add(bomber);
		battle.requests.add(new HelpRequest(9999, own.squads.getFirst().id, ArmyScene.PLACE, target, 0,
			OptionalInt.of(bomber.id)));
		return bomber;
	}

	private static double health(Craft craft) {
		return BattleScene.RULES.catalog().unit(craft.typeId).orElseThrow().parts().keySet().stream()
			.mapToDouble(part -> craft.partHealth.getOrDefault(part, 1.0)).sum();
	}

	private static double health(Army army) {
		return BattleScene.soldiers(army).stream().mapToDouble(soldier -> soldier.healthPart).sum();
	}

	private void noBullets(Army army) {
		BattleScene.soldiers(army).forEach(soldier -> soldier.ammunition = 0);
	}

	@Test
	void shipHitsTheFrontNearACoast() {
		Craft ship = ship(-60);
		noBullets(own);
		noBullets(enemy);
		fight();
		double before = health(enemy);
		steps(20);
		assertTrue(ship.heavyAmmunition < 40);
		assertTrue(health(enemy) < before);
	}

	@Test
	void inlandBattleHasNoSeaZone() {
		Craft ship = ship(-600);
		scene.craft(enemy, CANNON, 40);
		fight();
		steps(20);
		assertEquals(40, ship.heavyAmmunition);
		assertEquals(health(ship), BattleScene.RULES.catalog().unit(CRUISER).orElseThrow().parts().size(), 1e-9);
	}

	@Test
	void aircraftHitsTheRear() {
		Craft gun = craft(scene.craft(enemy, CANNON, 0));
		noBullets(own);
		noBullets(enemy);
		fight();
		double full = health(gun);
		steps(20);
		assertEquals(full, health(gun), 1e-9, "the soldiers protect the gun");
		bomber(Target.CRAFT);
		steps(100);
		assertTrue(health(gun) < full || !scene.state.military.crafts.contains(gun));
	}

	@Test
	void smallArmsDoNotReachTheRear() {
		scene.craft(enemy, CANNON, 0);
		fight();
		Line line = Line.of(scene.state, BattleScene.RULES.catalog(), battle, 1, 1, 100);
		assertEquals(Zone.REAR, line.crafts.getFirst().zone);
		noBullets(enemy);
		enemy.squads.getFirst().members.clear();
		Line bare = Line.of(scene.state, BattleScene.RULES.catalog(), battle, 1, 1, 100);
		assertEquals(Zone.FRONT, bare.crafts.getFirst().zone);
	}

	private double bomberAfterAttacks(boolean antiAir) {
		ZonesTest other = new ZonesTest();
		if (antiAir) {
			other.scene.craft(other.enemy, ANTI_AIR, 400);
		}
		other.noBullets(other.own);
		other.noBullets(other.enemy);
		other.fight();
		Craft bomber = other.bomber(Target.SOLDIERS);
		other.steps(40);
		return other.scene.state.military.crafts.contains(bomber) ? health(bomber) : 0;
	}

	@Test
	void antiAirProtectsItsZone() {
		double without = bomberAfterAttacks(false);
		assertEquals(BattleScene.RULES.catalog().unit(BOMBER).orElseThrow().parts().size(), without, 1e-9);
		assertTrue(bomberAfterAttacks(true) < without);
	}

	@Test
	void helpWorksInAFarBattle() {
		Squad gun = scene.craft(own, CANNON, 40);
		scene.add(enemy, RIFLEMAN, 24);
		fight();
		boolean answered = false;
		for (int step = 1; step <= 40 && !answered; step++) {
			Battles.advance(scene.state, BattleScene.RULES, step);
			answered = battle.requests.stream().anyMatch(request -> request.answeredBy().equals(OptionalInt.of(gun.id)));
		}
		assertTrue(answered);
	}

	@Test
	void planWorksInAFarBattle() {
		scene.craft(own, CANNON, 2);
		noBullets(own);
		noBullets(enemy);
		Strategy plan = ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, TestCatalogs.json(PLAN)).getOrThrow();
		scene.state.military.research.computeIfAbsent(ownKing.id, id -> new ResearchState()).finished.add(plan.topic());
		fight();
		Strategies.select(scene.state, BattleScene.RULES.catalog(), plan, own);
		double gap = battle.gap;
		for (int step = 1; step <= 60 && battle.gap == gap; step++) {
			Strategies.step(scene.state, BattleScene.RULES.catalog(), Map.of(plan.id(), plan),
				step * (long) FarBattle.STEP_TICKS, FarBattle.STEP_TICKS);
			Battles.advance(scene.state, BattleScene.RULES, step);
		}
		assertEquals(1, own.tactic.progress().orElseThrow().phase());
		assertTrue(battle.gap < gap, "the attack closes the gap after the guns are empty");
	}

	@Test
	void farAndNearBattleOfAllDomainsAgree() {
		for (UnitType unit : BattleScene.RULES.catalog().units()) {
			if (!unit.isCraft() || !unit.id().startsWith("civilizations:")) {
				continue;
			}
			Zone from = unit.domain() == Domain.AIR ? Zone.AIR : unit.domain() == Domain.SEA ? Zone.SEA : Zone.FRONT;
			for (String id : unit.weapons()) {
				WeaponType weapon = BattleScene.RULES.catalog().weapon(id).orElseThrow();
				if (weapon.weaponClass() == WeaponClass.CONTACT) {
					continue;
				}
				assertTrue(weapon.zones().isPresent(), id);
				assertEquals(weapon.aim().atAircraft(), weapon.zones().get().reach(from, Zone.AIR),
					id + " of " + unit.id() + " at aircraft");
			}
		}
	}

	@Test
	void longJumpContinuesInTheNextTicks() {
		BattleScene first = new BattleScene();
		BattleScene second = new BattleScene();
		Battle whole = big(first);
		Battle parts = big(second);
		Battles.advance(first.state, BattleScene.RULES, 12);
		int calls = 0;
		while (parts.doneStep < 12 && calls++ < 1000) {
			Battles.advance(second.state, BattleScene.RULES, 12, WorkBudget.ofFighterSteps(1));
		}
		assertTrue(calls > 1, "one call did " + parts.doneStep + " steps");
		assertEquals(whole, parts);
	}

	private static Battle big(BattleScene scene) {
		Battle battle = scene.battle(mixed(scene, "Arden"), mixed(scene, "Brenn"), 0);
		Wars.declare(scene.state, scene.state.kingdoms.get(0), scene.state.kingdoms.get(1), "test", 0);
		return battle;
	}

	private static Army mixed(BattleScene scene, String name) {
		Kingdom kingdom = scene.scene.kingdom(name, 300);
		Army army = scene.army(kingdom, RIFLEMAN, 120);
		for (String unit : new String[] {CANNON, CANNON, CANNON, "civilizations:tank", "civilizations:tank",
				"civilizations:howitzer", ANTI_AIR, ANTI_AIR, CRUISER, CRUISER}) {
			scene.craft(army, unit, 400);
		}
		return army;
	}

	@Test
	@Tag("speed")
	void costOf240SoldiersAnd20Craft() {
		double best = Double.MAX_VALUE;
		for (int run = 0; run < 3; run++) {
			best = Math.min(best, meanStep());
		}
		System.out.println("Far battle step of all domains: " + best + " ms");
		assertTrue(best < MOST_MILLIS, "mean " + best + " ms");
	}

	private static double meanStep() {
		long nanos = 0;
		int steps = 0;
		while (steps < 2 * WARM_UP) {
			BattleScene scene = new BattleScene();
			Battle battle = big(scene);
			for (int step = 1; step <= 20; step++) {
				long begin = System.nanoTime();
				Battles.advance(scene.state, BattleScene.RULES, battle.startStep + step);
				if (steps++ >= WARM_UP) {
					nanos += System.nanoTime() - begin;
				}
			}
		}
		return nanos / 1e6 / (steps - WARM_UP);
	}
}
