package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Squad;

public final class FootBattles {
	private FootBattles() {
	}

	public static void meetAnEnemy(ArmyScene armies, Squad squad) {
		BattleScene scene = new BattleScene(armies);
		Army own = Armies.ofSquad(scene.state, squad.id).orElseThrow();
		Battle battle = scene.battle(own, scene.army("Enemy", BattleScene.SWORDSMAN, 4), 0);
		Battles.advance(scene.state, BattleScene.RULES, battle.doneStep + 1);
	}
}
