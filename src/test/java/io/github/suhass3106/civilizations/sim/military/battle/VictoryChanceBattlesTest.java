package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.battle.EraBattles.Force;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.tactic.KnownBattlefield;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class VictoryChanceBattlesTest {
	private static final MilitaryCatalog CATALOG = BattleScene.RULES.catalog();
	private static final String TANK = "civilizations:tank";
	private static final int BATTLES = 200;
	private static final double MOST_DIFFERENCE = 0.2;

	private final BattleScene scene = new BattleScene();
	private final Army army = scene.army("One", BattleScene.SWORDSMAN, 12);

	private double strength() {
		return VictoryChance.strength(scene.state, CATALOG, army);
	}

	private Craft tank() {
		scene.craft(army, TANK, 10);
		return scene.state.military.crafts.getLast();
	}

	@Test
	void tankMakesAnArmyStronger() {
		double before = strength();
		Craft tank = tank();
		assertEquals(before + tank.crew.size() + CATALOG.unit(TANK).orElseThrow().countsAs(), strength(), 1e-9);
	}

	@Test
	void craftWithoutACrewCountsNothing() {
		Craft tank = tank();
		double manned = strength();
		tank.crew.clear();
		assertEquals(manned - CATALOG.unit(TANK).orElseThrow().countsAs(), strength(), 1e-9);
	}

	@Test
	void wreckCountsNothing() {
		Craft tank = tank();
		double whole = strength();
		tank.partHealth.put(CraftParts.body(CATALOG.unit(TANK).orElseThrow()), 0.0);
		assertEquals(whole - CATALOG.unit(TANK).orElseThrow().countsAs(), strength(), 1e-9);
	}

	@Test
	void woundedSoldierCountsLess() {
		double before = strength();
		BattleScene.soldiers(army).getFirst().healthPart = 0.5;
		assertEquals(before - 0.5, strength(), 1e-9);
	}

	@Test
	void hiddenCraftDoesNotChangeTheKnownChance() {
		Army enemy = scene.army("Two", BattleScene.SWORDSMAN, 12);
		var battle = scene.battle(army, enemy, 0);
		scene.craft(enemy, "civilizations:submarine", 10);
		Craft submarine = scene.state.military.crafts.getLast();
		double hidden = KnownBattlefield.of(scene.state, battle, army, CATALOG).enemy();
		submarine.seenUntil = Long.MAX_VALUE;
		double seen = KnownBattlefield.of(scene.state, battle, army, CATALOG).enemy();
		assertEquals(CATALOG.unit("civilizations:submarine").orElseThrow().countsAs(), seen - hidden, 1e-9);
	}

	@Test
	void estimateAgreesWithTheBattles() {
		List<String> wrong = new ArrayList<>();
		for (int older = 0; older < EraBattles.SOLDIERS.size(); older++) {
			for (int later = older + 1; later < EraBattles.SOLDIERS.size(); later++) {
				Force first = Force.of(EraBattles.SOLDIERS.get(older), 24);
				Force second = Force.of(EraBattles.SOLDIERS.get(later), 24);
				check(wrong, (older + 1) + "-" + (later + 1), first, second);
				check(wrong, (older + 1) + "-" + (later + 1) + " with guns", first.with(EraBattles.GUNS.get(older), 1),
					second.with(EraBattles.GUNS.get(later), 1));
			}
		}
		assertTrue(wrong.isEmpty(), "the estimate is wrong: " + wrong);
	}

	private static void check(List<String> wrong, String name, Force first, Force second) {
		double wins = EraBattles.winsOfTheSecond(first, second, BATTLES);
		double chance = EraBattles.chanceOfTheSecond(first, second);
		String line = String.format("%s: wins %.2f, estimate %.2f", name, wins, chance);
		System.out.println("Estimate " + line);
		if (Math.abs(wins - chance) > MOST_DIFFERENCE) {
			wrong.add(line);
		}
	}
}
