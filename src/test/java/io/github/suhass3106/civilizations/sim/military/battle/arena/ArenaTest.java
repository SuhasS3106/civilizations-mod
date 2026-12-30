package io.github.suhass3106.civilizations.sim.military.battle.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.battle.Hit;
import io.github.suhass3106.civilizations.sim.military.battle.HitRules;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaResult.Fate;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup.Start;
import io.github.suhass3106.civilizations.sim.military.mind.ActionKind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class ArenaTest {
	private static final CombatValues SWORD = new CombatValues(24, 6, 20, 2.5, "sword", 10, 0, 0, 0, 0, true);
	private static final CombatValues BOW = new CombatValues(20, 4, 40, 32, "bow", 0, 0, 0, 0, 0, false);
	private static final ArenaMind ATTACK = view -> ActionKind.ATTACK;
	private static final ArenaMind HOLD = view -> ActionKind.HOLD;
	private static final ArenaMind BLOCK = view -> ActionKind.BLOCK;
	private static final int LONG = 2400;

	private static Start sword(double x, double z) {
		return new Start(x, z, SWORD, false, 0, 0.2);
	}

	private static Start bow(double x, double z) {
		return new Start(x, z, BOW, true, 32, 0.2);
	}

	private static ArenaSetup twelveAgainstTwelve() {
		List<Start> red = new ArrayList<>();
		List<Start> blue = new ArrayList<>();
		for (int i = 0; i < 12; i++) {
			red.add(i < 8 ? sword(10, 10 + i * 2) : bow(6, i * 2));
			blue.add(i < 8 ? sword(38, 10 + i * 2) : bow(42, i * 2));
		}
		return new ArenaSetup(new ArenaGround(48, 48).wall(24, 0, 24, 16).forest(28, 20, 34, 30)
			.height(12, 20, 16, 30, 1), red, blue, LONG);
	}

	private static ArenaResult duel(ArenaGround ground, Start red, Start blue, ArenaMind mind, ArenaMind enemy, int ticks) {
		return Arena.run(new ArenaSetup(ground, List.of(red), List.of(blue), ticks), mind, enemy, 1);
	}

	@Test
	void sameSeedSameResult() {
		ArenaResult first = Arena.run(twelveAgainstTwelve(), ATTACK, ATTACK, 7);
		assertEquals(first, Arena.run(twelveAgainstTwelve(), ATTACK, ATTACK, 7));
		assertTrue(first.ticks() < LONG, "ticks " + first.ticks());
		assertTrue(first.winnerSide() != ArenaResult.NOBODY || first.living(0) + first.living(1) == 0);
	}

	@Test
	void archerDecidesAgainInTheTickAfterAShot() {
		List<Integer> cooldowns = new ArrayList<>();
		ArenaMind remembers = view -> {
			cooldowns.add(view.self().cooldown());
			return ActionKind.ATTACK;
		};
		duel(new ArenaGround(40, 10), bow(5, 5), sword(25, 5), remembers, HOLD, 100);
		assertTrue(cooldowns.contains(BOW.attackInterval() - 1), "decided at " + cooldowns);
	}

	private static ArenaResult archerWithAStandingAndAComingEnemy(ArenaMind archer) {
		ArenaSetup setup = new ArenaSetup(new ArenaGround(40, 40), List.of(bow(10, 25)), List.of(sword(20, 25), sword(10, 13)), 80);
		ArenaMind enemies = view -> view.self().index == 2 && view.distance() > 8 ? ActionKind.ATTACK : ActionKind.HOLD;
		return Arena.run(setup, archer, enemies, 1);
	}

	@Test
	void archerKeepsItsTargetWhenAnotherEnemyComesALittleNearer() {
		List<Integer> targets = new ArrayList<>();
		List<Integer> nearest = new ArrayList<>();
		archerWithAStandingAndAComingEnemy(view -> {
			targets.add(view.target().index);
			nearest.add(view.nearest().index);
			return ActionKind.BLOCK;
		});
		assertTrue(nearest.contains(2), "the second enemy comes nearer");
		assertEquals(List.of(1), targets.stream().distinct().toList());
	}

	@Test
	void archerStepsBackFromTheNearestEnemy() {
		Fate archer = archerWithAStandingAndAComingEnemy(view -> view.nearest().index == 2 ? ActionKind.BACK : ActionKind.BLOCK)
			.fates().getFirst();
		assertTrue(archer.z() > 26, "archer at " + archer.x() + ", " + archer.z());
		assertEquals(10, archer.x(), 0.5);
	}

	@Test
	void wallStopsAnArrow() {
		ArenaGround open = new ArenaGround(40, 10);
		assertTrue(duel(open, bow(5, 5), sword(25, 5), ATTACK, HOLD, 100).fates().getFirst().hits() > 0);
		ArenaGround walled = new ArenaGround(40, 10).wall(15, 0, 15, 9);
		Fate archer = duel(walled, bow(5, 5), sword(25, 5), ATTACK, HOLD, LONG).fates().getFirst();
		assertEquals(0, archer.hits());
		ArenaMind shootsFirst = view -> view.tick() < 10 ? ActionKind.ATTACK : ActionKind.HOLD;
		ArenaMind behindTheWall = view -> ActionKind.DODGE;
		ArenaGround half = new ArenaGround(40, 40).wall(15, 21, 15, 39);
		assertEquals(0, duel(half, bow(5, 20.5), new Start(17, 20.5, SWORD, false, 0, 1), shootsFirst, behindTheWall, 60)
			.fates().getFirst().hits());
	}

	@Test
	void nobodyWalksThroughAWall() {
		ArenaGround walled = new ArenaGround(40, 40).wall(20, 0, 20, 39);
		for (ArenaMind mind : List.of(ATTACK, view -> ActionKind.DODGE, view -> ActionKind.BACK, view -> ActionKind.COVER)) {
			ArenaResult result = duel(walled, sword(18, 20), sword(22, 20), mind, mind, LONG);
			assertTrue(result.fates().get(0).x() < 20, "red at " + result.fates().get(0).x());
			assertTrue(result.fates().get(1).x() >= 21, "blue at " + result.fates().get(1).x());
			assertEquals(2, result.living(0) + result.living(1));
		}
	}

	@Test
	void soldierFindsTheWayAroundAWall() {
		ArenaGround ground = new ArenaGround(40, 40).wall(20, 0, 20, 36);
		assertTrue(duel(ground, sword(18, 5), sword(22, 5), ATTACK, HOLD, LONG).fates().getFirst().hits() > 0);
	}

	@Test
	void nobodyClimbsTwoBlocks() {
		ArenaGround cliff = new ArenaGround(40, 10).height(20, 0, 39, 9, 2);
		assertTrue(duel(cliff, sword(15, 5), sword(30, 5), ATTACK, HOLD, 400).fates().getFirst().x() < 20);
		ArenaGround step = new ArenaGround(40, 10).height(20, 0, 39, 9, 1);
		assertTrue(duel(step, sword(15, 5), sword(30, 5), ATTACK, HOLD, 400).fates().getFirst().x() > 20);
	}

	@Test
	void hitsUseHitRules() {
		ArenaGround ground = new ArenaGround(10, 10);
		double expected = SWORD.maxHealth() - HitRules.apply(new Hit(6, true, 0), SWORD, 0, 0, false).healthLost();
		assertEquals(expected / SWORD.maxHealth(),
			duel(ground, sword(4, 5), sword(6, 5), ATTACK, HOLD, 1).fates().get(1).healthPart(), 1e-9);
		ArenaMind late = view -> view.tick() < 10 ? ActionKind.HOLD : ActionKind.ATTACK;
		assertEquals(1, duel(ground, sword(4, 5), sword(6, 5), late, BLOCK, 21).fates().get(1).healthPart());
		assertTrue(duel(ground, sword(4, 5), sword(6, 5), ATTACK, BLOCK, 1).fates().get(1).healthPart() < 1);
	}

	@Test
	void hitPushesTheTargetAwayAndAShieldStopsThePush() {
		ArenaGround ground = new ArenaGround(20, 10);
		assertEquals(7.27, duel(ground, sword(4, 5), sword(6, 5), ATTACK, HOLD, 11).fates().get(1).x(), 0.1);
		ArenaMind late = view -> view.tick() < 10 ? ActionKind.HOLD : ActionKind.ATTACK;
		assertEquals(6, duel(ground, sword(4, 5), sword(6, 5), late, BLOCK, 25).fates().get(1).x(), 1e-9);
	}

	@Test
	void twoSwordsmenAtMostAttackOneEnemy() {
		ArenaSetup setup = new ArenaSetup(new ArenaGround(40, 40), List.of(sword(10, 9), sword(10, 10), sword(10, 11)),
			List.of(sword(15, 10), sword(15, 30)), 40);
		ArenaResult result = Arena.run(setup, ATTACK, HOLD, 1);
		assertEquals(1, result.fates().subList(0, 3).stream().filter(fate -> fate.z() > 13).count());
	}

	@Test
	void archerStepsAsideForAFriendInTheWay() {
		ArenaSetup setup = new ArenaSetup(new ArenaGround(40, 10), List.of(bow(5, 5), sword(8, 5)), List.of(sword(25, 5)), 4);
		Fate archer = Arena.run(setup, view -> view.self().canShoot() ? ActionKind.ATTACK : ActionKind.HOLD, HOLD, 1)
			.fates().getFirst();
		assertEquals(0, archer.shots());
		assertTrue(archer.z() > 5, "archer at " + archer.z());
	}

	@Test
	void sideRunsAwayAfterHeavyLosses() {
		List<Start> strong = new ArrayList<>();
		List<Start> weak = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			strong.add(sword(10 - i * 3, 10 + i * 2));
			weak.add(bow(13, 10 + i * 2));
		}
		ArenaResult result = Arena.run(new ArenaSetup(new ArenaGround(40, 40), strong, weak, LONG), ATTACK, HOLD, 1);
		assertEquals(0, result.winnerSide());
		assertTrue(result.living(1) > 0 && result.living(1) < 6, "living " + result.living(1));
	}

	@Test
	void swordsmanRaisesTheShieldBetweenBlows() {
		ArenaMind blocksFirst = view -> view.tick() < 30 ? ActionKind.BLOCK : ActionKind.ATTACK;
		ArenaMind holdsFirst = view -> view.tick() < 10 ? ActionKind.HOLD : ActionKind.ATTACK;
		ArenaResult result = duel(new ArenaGround(10, 10), sword(4, 5), sword(6, 5), blocksFirst, holdsFirst, 35);
		for (Fate fate : result.fates()) {
			assertEquals(1, fate.hits());
			assertEquals(1, fate.healthPart());
		}
	}

	@Test
	void equalSidesWinHalf() {
		double wins = 0;
		for (int seed = 0; seed < 1000; seed++) {
			List<Start> red = new ArrayList<>();
			List<Start> blue = new ArrayList<>();
			for (int i = 0; i < 6; i++) {
				red.add(bow(10, 10 + i * 3));
				blue.add(bow(30, 10 + i * 3));
			}
			int winner = Arena.run(new ArenaSetup(new ArenaGround(40, 40), red, blue, LONG), ATTACK, ATTACK, seed).winnerSide();
			wins += winner == 0 ? 1 : winner == ArenaResult.NOBODY ? 0.5 : 0;
		}
		assertEquals(500, wins, 50);
	}

	@Test
	@Tag("speed")
	void twelveAgainstTwelveTakesLessThanFiveMilliseconds() {
		int battles = 200;
		for (int seed = 0; seed < battles; seed++) {
			Arena.run(twelveAgainstTwelve(), ATTACK, ATTACK, seed);
		}
		long begin = System.nanoTime();
		for (int seed = 0; seed < battles; seed++) {
			Arena.run(twelveAgainstTwelve(), ATTACK, ATTACK, seed);
		}
		double millis = (System.nanoTime() - begin) / 1e6 / battles;
		System.out.println("Arena of 12 against 12: " + millis + " ms");
		assertTrue(millis < 5, "mean " + millis + " ms");
	}
}
