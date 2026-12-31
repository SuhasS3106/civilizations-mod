package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class BattleWorkTest {
	private static final int FIGHTERS = 24;
	private static final int JUMP_TICKS = 2_400;
	private static final double LONGEST_JUMP_MS = 400;

	private static BattleScene twelveAgainstTwelve() {
		return battleOf(12);
	}

	private static BattleScene battleOf(int soldiers) {
		BattleScene scene = new BattleScene();
		scene.battle(scene.army("Arden", BattleScene.SWORDSMAN, soldiers),
			scene.army("Brenn", BattleScene.SWORDSMAN, soldiers), 0);
		return scene;
	}

	private static Simulation simulation() {
		return new Simulation(SimConfig.defaults(), RailSettings.defaults(), KingdomSettings.defaults(),
			() -> BattleScene.RULES);
	}

	@Test
	void theBudgetCountsFighters() {
		BattleScene scene = twelveAgainstTwelve();
		Battle battle = scene.state.military.battles.getFirst();
		Battles.advance(scene.state, BattleScene.RULES, 30, WorkBudget.ofFighterSteps(FIGHTERS * 5));
		assertEquals(5, battle.doneStep);
	}

	@Test
	void aBudgetIsUsedAfterItsLastUnit() {
		WorkBudget budget = WorkBudget.ofFighterSteps(3);
		budget.use(1);
		budget.use(1);
		assertFalse(budget.isUsed());
		budget.use(1);
		assertTrue(budget.isUsed());
	}

	@Test
	void aBattleWithNoPlaceInTheFrontStillUsesTheBudget() {
		BattleScene scene = twelveAgainstTwelve();
		Battle battle = scene.state.military.battles.getFirst();
		BattleRules nobodyFights = new BattleRules(BattleScene.RULES.catalog(), BattleScene.RULES.calibration(), 0, 0);
		Battles.advance(scene.state, nobodyFights, 30, WorkBudget.ofFighterSteps(3));
		assertTrue(battle.doneStep <= 3, "did " + battle.doneStep + " steps");
	}

	@Test
	void oneJumpIsEqualToManySmallSteps() {
		CivWorldState jump = twelveAgainstTwelve().state;
		CivWorldState steps = jump.copy();
		simulation().advance(jump, JUMP_TICKS);
		Simulation small = simulation();
		for (int tick = 1; tick <= JUMP_TICKS; tick++) {
			small.advance(steps, tick);
		}
		assertEquals(jump, steps);
	}

	@Test
	@Tag("speed")
	void theWorkOfOneJumpIsShort() {
		workOfOneJump();
		double millis = workOfOneJump();
		System.out.println("Battle work of one jump: " + millis + " ms");
		assertTrue(millis < LONGEST_JUMP_MS, "the work of one jump takes " + millis + " ms");
	}

	private static double workOfOneJump() {
		WorkBudget budget = WorkBudget.ofFighterSteps(Simulation.JUMP_BATTLE_WORK);
		long nanos = 0;
		while (!budget.isUsed()) {
			BattleScene scene = battleOf(80);
			scene.battle(scene.army("Corin", BattleScene.SWORDSMAN, 80), scene.army("Doran", BattleScene.SWORDSMAN, 80), 0);
			long begin = System.nanoTime();
			Battles.advance(scene.state, BattleScene.RULES, 400, budget);
			nanos += System.nanoTime() - begin;
		}
		return nanos / 1e6;
	}
}
