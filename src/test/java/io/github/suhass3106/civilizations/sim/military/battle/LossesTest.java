package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import java.util.List;
import org.junit.jupiter.api.Test;

class LossesTest {
	private static Squad squad() {
		Squad squad = new BattleScene().army("Arden", BattleScene.SWORDSMAN, 10).squads.getFirst();
		squad.leader = squad.members.getLast().id;
		return squad;
	}

	private static void kill(Squad squad, int count) {
		List<Soldier> dead = squad.members.subList(0, count);
		dead.forEach(soldier -> soldier.state = SoldierState.DEAD);
		Losses.settle(squad, false, 1);
	}

	@Test
	void deathsInOneStepCostTheSameMoraleAsDeathsOneByOne() {
		Squad together = squad();
		Squad oneByOne = squad();
		kill(together, 4);
		for (int i = 0; i < 4; i++) {
			kill(oneByOne, 1);
		}
		assertEquals(oneByOne.morale, together.morale, 1.0E-9);
		assertEquals(6, together.members.size());
	}
}
