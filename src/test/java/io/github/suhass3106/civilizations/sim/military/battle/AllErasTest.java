package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

class AllErasTest {
	private static final List<String> SOLDIERS = List.of("civilizations:swordsman", "civilizations:musketeer",
		"civilizations:rifleman", "civilizations:assault_infantry", "civilizations:mechanised_infantry");
	private static final List<String> GUNS = List.of("civilizations:catapult", "civilizations:cannon",
		"civilizations:field_gun", "civilizations:tank", "civilizations:battle_tank");
	private static final int SHELLS = 40;
	private static final int BATTLES = 40;
	private static final int MOST_STEPS = 6000;
	private static final int EQUAL = 24;
	private static final double LONGEST_STEP_MS = 5;

	private static Battle battle(BattleScene scene, String older, int many, String later, int few, long step) {
		Army first = scene.army("Older", older, many);
		Army second = scene.army("Later", later, few);
		List.of(first, second).forEach(army -> BattleScene.soldiers(army).forEach(soldier ->
			soldier.ammunition = Math.max(32, (int) BattleScene.RULES.catalog().unit(soldier.unitId).orElseThrow()
				.supply().ammunitionPerDay())));
		return scene.battle(first, second, step);
	}

	private static double winsWithGuns(int older, int later) {
		double wins = 0;
		for (int i = 0; i < BATTLES; i++) {
			BattleScene scene = new BattleScene();
			Battle battle = battle(scene, SOLDIERS.get(older), EQUAL, SOLDIERS.get(later), EQUAL, i * 5000L);
			scene.craft(scene.state.military.armies.get(0), GUNS.get(older), SHELLS);
			scene.craft(scene.state.military.armies.get(1), GUNS.get(later), SHELLS);
			int winner = scene.finish(battle, MOST_STEPS).winnerSide();
			wins += winner == 1 ? 1 : winner == BattleReport.NOBODY ? 0.5 : 0;
		}
		return 100 * wins / BATTLES;
	}

	private static double winsOfTheLater(String older, int many, String later, int few) {
		double wins = 0;
		for (int i = 0; i < BATTLES; i++) {
			BattleScene scene = new BattleScene();
			int winner = scene.finish(battle(scene, older, many, later, few, i * 5000L), MOST_STEPS).winnerSide();
			wins += winner == 1 ? 1 : winner == BattleReport.NOBODY ? 0.5 : 0;
		}
		return 100 * wins / BATTLES;
	}

	@Test
	void eachEraPairGivesAReasonableResult() {
		List<String> wrong = new ArrayList<>();
		for (int older = 0; older < SOLDIERS.size(); older++) {
			for (int later = older + 1; later < SOLDIERS.size(); later++) {
				double wins = winsWithGuns(older, later);
				System.out.println("Era " + (older + 1) + " against era " + (later + 1) + ": later wins " + wins
					+ " %, without guns " + winsOfTheLater(SOLDIERS.get(older), EQUAL, SOLDIERS.get(later), EQUAL) + " %");
				if (wins < 55) {
					wrong.add((older + 1) + "-" + (later + 1) + " " + wins);
				}
			}
		}
		assertTrue(wrong.isEmpty(), "the later era does not win: " + wrong);
	}

	@Test
	void eraFourArmyCanStillWinWithMoreSoldiers() {
		double wins = winsOfTheLater(SOLDIERS.get(3), 3 * EQUAL, SOLDIERS.get(4), EQUAL);
		assertTrue(wins < 50, "the modern army wins " + wins);
	}

	@Test
	void riflemenDoNotCrushLaterInfantry() {
		double vsAssault = 100.0 - winsOfTheLater(SOLDIERS.get(2), EQUAL, SOLDIERS.get(3), EQUAL);
		double vsMech = 100.0 - winsOfTheLater(SOLDIERS.get(2), EQUAL, SOLDIERS.get(4), EQUAL);
		double vsMusket = winsOfTheLater(SOLDIERS.get(1), EQUAL, SOLDIERS.get(2), EQUAL);
		System.out.println("Riflemen vs assault=" + vsAssault + "% mech=" + vsMech + "% musket=" + vsMusket + "%");
		assertTrue(vsAssault <= 45.0, "riflemen win too much vs assault: " + vsAssault);
		assertTrue(vsMech <= 35.0, "riflemen win too much vs mech: " + vsMech);
		assertTrue(vsMusket >= 70.0, "riflemen win too little vs musket: " + vsMusket);
	}

	@Test
	@Tag("speed")
	void battleOf240StaysInTheLimits() {
		BattleScene scene = new BattleScene();
		Battle battle = battle(scene, SOLDIERS.get(4), 120, SOLDIERS.get(4), 120, 0);
		int steps = 0;
		long start = System.nanoTime();
		while (scene.state.military.battles.contains(battle) && steps < MOST_STEPS) {
			Battles.advance(scene.state, BattleScene.RULES, battle.doneStep + 1);
			steps++;
		}
		double each = (System.nanoTime() - start) / 1e6 / steps;
		System.out.println("Battle of 240: " + steps + " steps, " + each + " ms each");
		assertTrue(each < LONGEST_STEP_MS, "a step takes " + each + " ms");
	}
}
