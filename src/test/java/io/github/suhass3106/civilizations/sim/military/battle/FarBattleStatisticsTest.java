package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class FarBattleStatisticsTest {
	private static final int BATTLES = 1000;
	private static final int MOST_STEPS = 2000;
	private static final int WARM_UP = 400;
	private static final double MOST_MILLIS = 0.2;

	private static double wins(String unit, int own, int enemy, double frontWidth) {
		double wins = 0;
		for (int i = 0; i < BATTLES; i++) {
			BattleScene scene = new BattleScene();
			Battle battle = scene.battle(scene.army("Arden", unit, own), scene.army("Brenn", unit, enemy), i * 5000L);
			battle.frontWidth = frontWidth;
			int winner = scene.finish(battle, MOST_STEPS).winnerSide();
			wins += winner == 0 ? 1 : winner == BattleReport.NOBODY ? 0.5 : 0;
		}
		return 100 * wins / BATTLES;
	}

	@Test
	void equalSidesWinHalf() {
		assertEquals(50, wins(BattleScene.SWORDSMAN, 12, 12, Reach.NO_LIMIT), 4);
		assertEquals(50, wins(BattleScene.ARCHER, 12, 12, Reach.NO_LIMIT), 4);
	}

	@Test
	void equalSidesWinHalfInOneWorld() {
		BattleScene scene = new BattleScene();
		Kingdom arden = scene.scene.kingdom("Arden", 40);
		Kingdom brenn = scene.scene.kingdom("Brenn", 40);
		double wins = 0;
		for (int i = 0; i < BATTLES; i++) {
			Army first = scene.army(arden, BattleScene.SWORDSMAN, 10);
			Army second = scene.army(brenn, BattleScene.SWORDSMAN, 10);
			Battle battle = scene.battle(first, second, i * 5000L);
			int winner = scene.finish(battle, MOST_STEPS).winnerSide();
			wins += winner == 0 ? 1 : winner == BattleReport.NOBODY ? 0.5 : 0;
			scene.state.military.armies.remove(first);
			scene.state.military.armies.remove(second);
			scene.scene.capital(arden).citizens.clear();
			scene.scene.capital(brenn).citizens.clear();
		}
		assertEquals(50, 100 * wins / BATTLES, 4);
	}

	@Test
	void oneMoreSoldierNeverHurts() {
		double before = wins(BattleScene.SWORDSMAN, 5, 12, Reach.NO_LIMIT);
		for (int own = 6; own <= 20; own++) {
			double now = wins(BattleScene.SWORDSMAN, own, 12, Reach.NO_LIMIT);
			assertTrue(now >= before - 2, own + " soldiers win " + now + ", one less wins " + before);
			before = now;
		}
		assertTrue(before > 90, "20 against 12 win " + before);
	}

	@Test
	void narrowFrontHelpsTheSmallerSide() {
		double open = wins(BattleScene.SWORDSMAN, 12, 13, Reach.NO_LIMIT);
		double narrow = wins(BattleScene.SWORDSMAN, 12, 13, 5);
		System.out.println("Wins of 12 against 13: open " + open + ", narrow " + narrow);
		assertTrue(narrow > open + 2, "open " + open + ", narrow " + narrow);
	}

	@Test
	@Tag("speed")
	void farStepCost() {
		double best = Double.MAX_VALUE;
		for (int run = 0; run < 3; run++) {
			best = Math.min(best, meanStep());
		}
		System.out.println("Far battle step: " + best + " ms");
		assertTrue(best < MOST_MILLIS, "mean " + best + " ms");
	}

	private static double meanStep() {
		long nanos = 0;
		int steps = 0;
		for (int i = 0; steps < 2 * WARM_UP; i++) {
			BattleScene scene = new BattleScene();
			Battle battle = scene.battle(big(scene, "Arden"), big(scene, "Brenn"), i * 100L);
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

	private static Army big(BattleScene scene, String name) {
		Kingdom kingdom = scene.scene.kingdom(name, 200);
		Army army = scene.army(kingdom, BattleScene.SWORDSMAN, 70);
		scene.add(army, BattleScene.ARCHER, 50);
		for (int i = 0; i < 10; i++) {
			scene.craft(army, "testpack:test_tank", 40);
		}
		return army;
	}
}
