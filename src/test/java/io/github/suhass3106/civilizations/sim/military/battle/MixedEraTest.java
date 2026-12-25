package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import org.junit.jupiter.api.Test;

class MixedEraTest {
	private static final int BATTLES = 200;
	private static final int MOST_STEPS = 2000;
	private static final double AMBUSH_GAP = 6;

	private static double winsOfMuskets(int muskets, int swords, Ground ground, double gap) {
		double wins = 0;
		for (int i = 0; i < BATTLES; i++) {
			BattleScene scene = new BattleScene();
			Army modern = scene.army("Arden", "civilizations:musketeer", muskets);
			Battle battle = scene.battle(modern, scene.army("Brenn", BattleScene.SWORDSMAN, swords), i * 5000L);
			battle.ground = ground;
			battle.gap = Math.min(battle.gap, gap);
			int winner = scene.finish(battle, MOST_STEPS).winnerSide();
			wins += winner == 0 ? 1 : winner == BattleReport.NOBODY ? 0.5 : 0;
		}
		return 100 * wins / BATTLES;
	}

	@Test
	void mixedEraBattleFavoursMuskets() {
		double wins = winsOfMuskets(24, 24, Ground.OPEN, Double.MAX_VALUE);
		assertTrue(wins > 70, "muskets win " + wins);
	}

	@Test
	void medievalAmbushCanStillWin() {
		double wins = winsOfMuskets(24, 24, Ground.FOREST, AMBUSH_GAP);
		assertTrue(wins < 50, "muskets win " + wins);
	}
}
