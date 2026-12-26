package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import java.util.List;
import java.util.stream.IntStream;

final class EraBattles {
	static final List<String> SOLDIERS = List.of("civilizations:swordsman", "civilizations:musketeer",
		"civilizations:rifleman", "civilizations:assault_infantry", "civilizations:mechanised_infantry");
	static final List<String> GUNS = List.of("civilizations:catapult", "civilizations:cannon",
		"civilizations:field_gun", "civilizations:tank", "civilizations:battle_tank");
	private static final int SHELLS = 40;
	private static final int MOST_STEPS = 6000;

	record Force(String soldier, int soldiers, String craft, int crafts) {
		static Force of(String soldier, int soldiers) {
			return new Force(soldier, soldiers, "", 0);
		}

		Force with(String gun, int number) {
			return new Force(soldier, soldiers, gun, number);
		}
	}

	private EraBattles() {
	}

	private static Army army(BattleScene scene, String name, Force force) {
		Army army = scene.army(scene.scene.kingdom(name, force.soldiers + 12 * force.crafts + 30), force.soldier,
			force.soldiers);
		BattleScene.soldiers(army).forEach(soldier -> soldier.ammunition = Math.max(32, (int) BattleScene.RULES
			.catalog().unit(soldier.unitId).orElseThrow().supply().ammunitionPerDay()));
		for (int i = 0; i < force.crafts; i++) {
			scene.craft(army, force.craft, SHELLS);
		}
		return army;
	}

	static double winsOfTheSecond(Force first, Force second, int battles) {
		return IntStream.range(0, battles).parallel().mapToDouble(i -> {
			BattleScene scene = new BattleScene();
			Battle battle = scene.battle(army(scene, "First", first), army(scene, "Second", second), i * 5000L);
			int winner = scene.finish(battle, MOST_STEPS).winnerSide();
			return winner == 1 ? 1 : winner == BattleReport.NOBODY ? 0.5 : 0;
		}).average().orElseThrow();
	}

	static double chanceOfTheSecond(Force first, Force second) {
		BattleScene scene = new BattleScene();
		Army one = army(scene, "First", first);
		Army two = army(scene, "Second", second);
		return VictoryChance.of(VictoryChance.strength(scene.state, BattleScene.RULES.catalog(), two),
			VictoryChance.strength(scene.state, BattleScene.RULES.catalog(), one));
	}
}
