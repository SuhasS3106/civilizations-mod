package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import org.junit.jupiter.api.Test;

class MachineGunTest {
	private static final int BATTLES = 60;
	private static final int MOST_STEPS = 2000;

	private static Army gunners(BattleScene scene, int guns) {
		Army army = scene.army("Arden", "civilizations:machine_gun", guns);
		BattleScene.soldiers(army).forEach(soldier -> soldier.ammunition = 400);
		scene.order(army, "hold");
		return army;
	}

	@Test
	void machineGunStopsAChargeInTheOpen() {
		double wins = 0;
		for (int i = 0; i < BATTLES; i++) {
			BattleScene scene = new BattleScene();
			Battle battle = scene.battle(gunners(scene, 4), scene.army("Brenn", BattleScene.SWORDSMAN, 24), i * 5000L);
			wins += scene.finish(battle, MOST_STEPS).winnerSide() == 0 ? 1 : 0;
		}
		assertTrue(wins / BATTLES > 0.8, "machine guns win " + wins + " of " + BATTLES);
	}

	@Test
	void farFireSuppressesTheSquadThatItHits() {
		BattleScene scene = new BattleScene();
		Army charge = scene.army("Brenn", BattleScene.SWORDSMAN, 24);
		Battle battle = scene.battle(gunners(scene, 4), charge, 0);
		double most = 0;
		for (int i = 0; i < 40; i++) {
			Battles.advance(scene.state, BattleScene.RULES, battle.doneStep + 1);
			long tick = battle.doneStep * FarBattle.STEP_TICKS;
			most = Math.max(most, charge.squads.stream().mapToDouble(squad -> Suppression.of(squad, tick)).max()
				.orElse(0));
		}
		assertTrue(most > Suppression.LOOKS_FOR_COVER, "suppression " + most);
	}
}
