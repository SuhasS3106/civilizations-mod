package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.battle.EraBattles.Force;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EraBalanceTest {
	private static final int BATTLES = 200;
	private static final int EQUAL = 24;
	private static final Map<String, Double> PRICES = Map.of("minecraft:wood", 5.0, "wood", 5.0, "metal", 20.0,
		"gunpowder", 20.0, "coal", 10.0, "steel", 40.0, "electronics", 120.0);
	private static final double LABOUR = 0.5;

	private final List<String> wrong = new ArrayList<>();

	private void check(String name, Force first, Force second, double least, double most) {
		double wins = 100 * EraBattles.winsOfTheSecond(first, second, BATTLES);
		String line = String.format("%s: %.0f %% (%.0f to %.0f)", name, wins, least, most);
		System.out.println("Balance " + line);
		if (wins < least || wins > most) {
			wrong.add(line);
		}
	}

	private void finish() {
		assertTrue(wrong.isEmpty(), () -> "out of the limits: " + wrong);
	}

	private static Force infantry(int era, int soldiers) {
		return Force.of(EraBattles.SOLDIERS.get(era), soldiers);
	}

	private static String id(String name) {
		return "civilizations:" + name;
	}

	private static double cost(String unit) {
		UnitType.Cost cost = BattleScene.RULES.catalog().unit(unit).orElseThrow().cost();
		return cost.labour() * LABOUR + cost.goods().entrySet().stream()
			.mapToDouble(good -> good.getValue() * PRICES.getOrDefault(good.getKey()
				.substring(good.getKey().indexOf(':') + 1), 10.0)).sum();
	}

	@Test
	void laterEraWinsWithEqualNumbers() {
		for (int era = 0; era + 1 < EraBattles.SOLDIERS.size(); era++) {
			check("era " + (era + 1) + " against " + (era + 2), infantry(era, EQUAL), infantry(era + 1, EQUAL), 55, 100);
			check("era " + (era + 1) + " against " + (era + 2) + " with guns",
				infantry(era, EQUAL).with(EraBattles.GUNS.get(era), 1),
				infantry(era + 1, EQUAL).with(EraBattles.GUNS.get(era + 1), 1), 55, 100);
		}
		finish();
	}

	@Test
	void olderEraWinsWithTwiceTheSoldiers() {
		for (int era = 0; era + 1 < EraBattles.SOLDIERS.size(); era++) {
			check("24 of era " + (era + 2) + " against 48 of era " + (era + 1), infantry(era + 1, EQUAL),
				infantry(era, 2 * EQUAL), 55, 100);
		}
		finish();
	}

	@Test
	void threeTimesTheArmyCanWinAgainstGuns() {
		for (int era = 0; era + 1 < EraBattles.SOLDIERS.size(); era++) {
			check("era " + (era + 2) + " with a gun against three times era " + (era + 1),
				infantry(era + 1, EQUAL).with(EraBattles.GUNS.get(era + 1), 1),
				infantry(era, 3 * EQUAL).with(EraBattles.GUNS.get(era), 3), 50, 100);
		}
		finish();
	}

	@Test
	void sameUnitsAreEqual() {
		EraBattles.SOLDIERS.forEach(unit ->
			check(unit + " against itself", Force.of(unit, EQUAL), Force.of(unit, EQUAL), 40, 60));
		finish();
	}

	@Test
	void antiUnitBeatsItsTarget() {
		check("tank against anti-tank crew", Force.of(id("rifleman"), 6).with(id("tank"), 1),
			Force.of(id("anti_tank_crew"), 6 + (int) (cost(id("tank")) / cost(id("anti_tank_crew")))), 60, 100);
		int knights = 24;
		check("knight against pikeman", Force.of(id("knight"), knights),
			Force.of(id("pikeman"), (int) (knights * cost(id("knight")) / cost(id("pikeman")))), 60, 100);
		finish();
	}
}
