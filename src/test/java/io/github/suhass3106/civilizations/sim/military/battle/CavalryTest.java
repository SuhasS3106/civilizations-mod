package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Horses;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CavalryTest {
	private static final String KNIGHT = "civilizations:knight";
	private static final String CAMP = "civilizations:army_camp";
	private static final String STABLE = "civilizations:stable";
	private static final TopicTree NO_TOPICS = new TopicTree(List.of(), era -> null);

	private final BattleScene scene = new BattleScene();

	private static void build(Village village, int id, String definition, int soldiers) {
		village.buildings.add(new Building(id, definition, 1, village.centre, 0, Set.of(), 0, 0));
		village.buildingEffects.put(id, Effects.camp(soldiers, 0, 0));
		village.buildRadius = 80;
	}

	private double marched(Army army) {
		Vec3d start = BattleScene.soldiers(army).getFirst().position;
		Vec3d end = start.add(new Vec3d(100_000, 0, 0));
		Marches.start(scene.state, army.id, March.straight(start, end, 1), Order.Giver.NOBODY);
		Marches.advance(scene.state, BattleScene.RULES.catalog(), 1000);
		return army.march.done();
	}

	@Test
	void ridersMarchFasterThanFootSoldiers() {
		double riders = marched(scene.army("Arden", KNIGHT, 6));
		double foot = marched(scene.army("Brask", BattleScene.SWORDSMAN, 6));
		assertEquals(0.35 / 0.2, riders / foot, 1e-6);
	}

	@Test
	void oneRiderWithoutAHorseSlowsTheArmy() {
		Army army = scene.army("Arden", KNIGHT, 6);
		BattleScene.soldiers(army).getLast().horseHealthPart = 0;
		assertEquals(marched(scene.army("Brask", BattleScene.SWORDSMAN, 6)), marched(army), 1e-6);
	}

	@Test
	void farBattleHurtsHorsesAndRiders() {
		Army riders = scene.army("Arden", KNIGHT, 12);
		List<Soldier> soldiers = BattleScene.soldiers(riders);
		Battle battle = scene.battle(riders, scene.army("Brask", BattleScene.SWORDSMAN, 12), 0);
		scene.finish(battle, 2000);
		assertTrue(soldiers.stream().anyMatch(soldier -> soldier.horseHealthPart < 1));
		assertTrue(soldiers.stream().anyMatch(soldier -> soldier.healthPart < 1));
		assertTrue(soldiers.stream().allMatch(soldier -> soldier.horseHealthPart >= 0));
	}

	@Test
	void ridersGoAroundTheLineToTheArchers() {
		Army riders = scene.army("Arden", KNIGHT, 12);
		Army enemy = scene.army("Brask", BattleScene.SWORDSMAN, 12);
		scene.add(enemy, BattleScene.ARCHER, 12);
		List<Soldier> targets = BattleScene.soldiers(enemy);
		Battle battle = scene.battle(riders, enemy, 0);
		for (int step = 1; targets.stream().allMatch(soldier -> soldier.healthPart == 1) && step < 500; step++) {
			Battles.advance(scene.state, BattleScene.RULES, battle.doneStep + 1);
		}
		assertTrue(targets.stream().filter(soldier -> soldier.healthPart < 1)
			.allMatch(soldier -> soldier.unitId.equals(BattleScene.ARCHER)));
		assertTrue(targets.stream().anyMatch(soldier -> soldier.healthPart < 1));
	}

	@Test
	void stableGivesNewHorses() {
		Kingdom arden = scene.scene.kingdom("Arden", 100);
		Village home = scene.scene.capital(arden);
		Soldier rider = BattleScene.soldiers(scene.army(arden, KNIGHT, 5)).getFirst();
		rider.position = new Vec3d(home.centre.x(), home.centre.y(), home.centre.z());
		rider.horseHealthPart = 0;
		Horses.daily(scene.state, BattleScene.RULES.catalog());
		assertEquals(0, rider.horseHealthPart);
		build(home, 901, STABLE, 10);
		Horses.daily(scene.state, BattleScene.RULES.catalog());
		assertEquals(0.5, rider.horseHealthPart);
	}

	@Test
	void campAndStableHaveTheirOwnPlaces() {
		Village home = scene.scene.capital(scene.scene.kingdom("Arden", 100));
		build(home, 900, CAMP, 10);
		build(home, 901, STABLE, 5);
		home.stockpile.setCapacity(5000);
		home.stockpile.add(Goods.WOOD, 1000);
		home.stockpile.add(Goods.METAL, 1000);
		assertInstanceOf(Recruitment.Accepted.class, recruit(home, BattleScene.SWORDSMAN, 10));
		assertInstanceOf(Recruitment.Accepted.class, recruit(home, KNIGHT, 5));
		assertEquals(new Recruitment.Refused(Recruitment.CAMP_FULL), recruit(home, KNIGHT, 1));
		for (int day = 0; day < Recruitment.TRAINING_DAYS; day++) {
			Recruitment.daily(scene.state, BattleScene.RULES.catalog());
		}
		assertEquals(new Recruitment.Refused(Recruitment.CAMP_FULL), recruit(home, BattleScene.SWORDSMAN, 1));
		assertEquals(new Recruitment.Refused(Recruitment.CAMP_FULL), recruit(home, KNIGHT, 1));
	}

	private Recruitment.Result recruit(Village village, String unit, int count) {
		return Recruitment.order(scene.state, BattleScene.RULES.catalog(), NO_TOPICS, village.id, unit, count);
	}
}
