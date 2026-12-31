package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.SavedReport;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FarBattleTest {
	private static final int LONG = 1200;
	private final BattleScene scene = new BattleScene();

	private static Simulation simulation() {
		return new Simulation(SimConfig.defaults(), RailSettings.defaults(), KingdomSettings.defaults(),
			() -> BattleScene.RULES);
	}

	private static CivWorldState saved(CivWorldState state) {
		return StateCodecs.strict(StateCodecs.STATE).parse(JsonOps.INSTANCE,
			StateCodecs.STATE.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow();
	}

	@Test
	void oneJumpEqualsManySteps() {
		scene.battle(scene.army("Arden", BattleScene.SWORDSMAN, 30), scene.army("Brenn", BattleScene.ARCHER, 30), 0);
		CivWorldState jumped = scene.state.copy();
		simulation().advance(jumped, LONG * Simulation.STEP_TICKS - 1);
		CivWorldState stepped = scene.state.copy();
		Simulation simulation = simulation();
		for (long tick = 7; tick < LONG * Simulation.STEP_TICKS; tick += 8) {
			simulation.advance(stepped, tick);
		}
		simulation.advance(stepped, LONG * Simulation.STEP_TICKS - 1);
		assertEquals(jumped, stepped);
		assertTrue(jumped.military.battles.isEmpty());
	}

	@Test
	void saveInTheMiddleChangesNothing() {
		scene.battle(scene.army("Arden", BattleScene.SWORDSMAN, 24), scene.army("Brenn", BattleScene.ARCHER, 24), 0);
		CivWorldState loaded = scene.state;
		CivWorldState whole = scene.state.copy();
		for (int step = 1; step <= 60; step++) {
			Battles.advance(whole, BattleScene.RULES, step);
			loaded = saved(loaded);
			Battles.advance(loaded, BattleScene.RULES, step);
		}
		assertEquals(whole, loaded);
	}

	@Test
	void livingDeadAndMissingAreTheStartNumber() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 40);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 40);
		Battle battle = scene.battle(first, second, 0);
		BattleReport report = scene.finish(battle, LONG);
		assertEquals(80, BattleScene.soldiers(first).size() + BattleScene.soldiers(second).size() + report.dead().size()
			+ report.missing().size());
		assertEquals(report.dead().size(), scene.state.villages.stream().flatMap(v -> v.citizens.stream())
			.filter(c -> c.dead).count());
	}

	@Test
	void theEndOfABattleSavesAReportForEachPlayerKingdom() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 40);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 10);
		scene.state.kingdoms.forEach(kingdom -> kingdom.rulers.add(new PlayerRef(new UUID(1, kingdom.id))));
		BattleReport report = scene.finish(scene.battle(first, second, 0), LONG);
		List<SavedReport> saved = scene.state.military.records.savedReports;
		assertEquals(List.of(first.kingdomId, second.kingdomId), saved.stream().map(SavedReport::kingdomId).toList());
		assertEquals(0, report.winnerSide());
		assertEquals(List.of(SavedReport.OWN, SavedReport.ENEMY), saved.stream().map(SavedReport::winnerSide).toList());
		assertEquals(List.of("Brenn", "Arden"), saved.stream().map(SavedReport::enemy).toList());
		assertEquals(report.dead().size(), saved.getFirst().lossesA() + saved.getFirst().lossesB());
		assertEquals(saved.getFirst().lossesA(), saved.getLast().lossesB());
		assertEquals(10 - BattleScene.soldiers(second).size() - report.missing().size(), saved.getLast().lossesA());
	}

	@Test
	void armyBreaksBeforeAllDie() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 36);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 36);
		BattleReport report = scene.finish(scene.battle(first, second, 0), LONG);
		Army loser = report.winnerSide() == 0 ? second : first;
		List<Soldier> left = BattleScene.soldiers(loser);
		assertTrue(left.size() >= 6, "left " + left.size());
		assertTrue(left.stream().allMatch(s -> s.state == SoldierState.BROKEN));
	}

	@Test
	void noAmmunitionMeansCloseCombat() {
		Army first = scene.army("Arden", BattleScene.ARCHER, 12);
		Army second = scene.army("Brenn", BattleScene.ARCHER, 12);
		BattleScene.soldiers(first).forEach(s -> s.ammunition = 0);
		BattleScene.soldiers(second).forEach(s -> s.ammunition = 0);
		Battle battle = scene.battle(first, second, 0);
		scene.finish(battle, LONG);
		assertFalse(battle.dead.isEmpty());
	}

	@Test
	void archersUseTheirAmmunition() {
		Army first = scene.army("Arden", BattleScene.ARCHER, 12);
		scene.battle(first, scene.army("Brenn", BattleScene.SWORDSMAN, 12), 0);
		Battles.advance(scene.state, BattleScene.RULES, 1);
		assertTrue(BattleScene.soldiers(first).stream().allMatch(s -> s.ammunition == 31));
	}

	@Test
	void noPossibleHitPausesTheBattle() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 12);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 12);
		scene.order(first, "hold");
		scene.order(second, "hold");
		Battle battle = scene.battle(first, second, 0);
		BattleReport report = FarBattle.step(battle, scene.state, BattleScene.RULES.catalog(),
			BattleScene.RULES.calibration(), 1);
		assertEquals(BattleReport.PAUSED, report.reason());
		Battles.advance(scene.state, BattleScene.RULES, FarBattle.STALEMATE_STEPS - 10);
		assertEquals(24, BattleScene.soldiers(first).size() + BattleScene.soldiers(second).size());
		scene.order(first, BattleScene.ATTACK);
		scene.finish(battle, LONG);
	}

	@Test
	void longPauseEndsInStalemate() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 12);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 12);
		scene.order(first, "hold");
		scene.order(second, "hold");
		Battle battle = scene.battle(first, second, 0);
		List<BattleReport> reports = Battles.advance(scene.state, BattleScene.RULES, FarBattle.STALEMATE_STEPS);
		assertEquals(1, reports.size());
		assertEquals(BattleReport.STALEMATE, reports.getFirst().reason());
		assertEquals(BattleReport.NOBODY, reports.getFirst().winnerSide());
		assertTrue(scene.state.military.battles.isEmpty());
	}

	@Test
	void emptySideEndsInOneStep() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 6);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 0);
		BattleReport report = scene.finish(scene.battle(first, second, 0), 1);
		assertEquals(0, report.winnerSide());
		scene.order(first, "retreat");
		assertEquals(BattleReport.NOBODY, scene.finish(scene.battle(first, second, 5), 1).winnerSide());
	}

	@Test
	void reserveEntersWhenSoldiersFall() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 24);
		Battle battle = scene.battle(first, scene.army("Brenn", BattleScene.SWORDSMAN, 12), 0);
		Squad reserve = first.squads.getFirst();
		battle.sides.set(0, new BattleSide(List.of(first.id), List.of(reserve.id)));
		Line before = Line.of(scene.state, BattleScene.RULES.catalog(), battle, 0, 1, 12);
		assertTrue(before.front.stream().noneMatch(f -> f.squad == reserve));
		first.squads.getLast().members.removeLast();
		Line after = Line.of(scene.state, BattleScene.RULES.catalog(), battle, 0, 1, 12);
		assertEquals(1, after.front.stream().filter(f -> f.squad == reserve).count());
	}

	@Test
	void twoHundredSeventyAgainst90GivesAFrontOf180And60() {
		assertArrayEquals(new int[] {180, 60}, FarBattle.places(270, 90, FarBattle.FRONT_LIMIT));
		assertArrayEquals(new int[] {30, 90}, FarBattle.places(30, 90, FarBattle.FRONT_LIMIT));
		assertArrayEquals(new int[] {239, 1}, FarBattle.places(5000, 1, FarBattle.FRONT_LIMIT));
	}

	@Test
	void twoBattlesShareTheServerLimitOf320() {
		scene.battle(scene.army("Arden", BattleScene.SWORDSMAN, 120), scene.army("Brenn", BattleScene.SWORDSMAN, 120), 0);
		assertEquals(1, Battles.share(scene.state, BattleScene.RULES));
		scene.battle(scene.army("Corvo", BattleScene.SWORDSMAN, 120), scene.army("Dalen", BattleScene.SWORDSMAN, 120), 0);
		assertEquals(320.0 / 480, Battles.share(scene.state, BattleScene.RULES), 1e-9);
	}

	@Test
	void sharesFollowTheNumbers() {
		assertArrayEquals(new int[] {180, 60}, FarBattle.places(270, 90, 240));
		Battle battle = scene.battle(scene.army("Arden", BattleScene.SWORDSMAN, 270),
			scene.army("Brenn", BattleScene.SWORDSMAN, 90), 0);
		assertEquals(180, Battles.front(scene.state, BattleScene.RULES, battle, 0, id -> false).size());
		assertEquals(60, Battles.front(scene.state, BattleScene.RULES, battle, 1, id -> false).size());
	}

	@Test
	void soldiersWithABodyKeepTheirPlaceInTheFront() {
		Army large = scene.army("Arden", BattleScene.SWORDSMAN, 270);
		Battle battle = scene.battle(large, scene.army("Brenn", BattleScene.SWORDSMAN, 90), 0);
		Soldier last = BattleScene.soldiers(large).getLast();
		assertFalse(Battles.front(scene.state, BattleScene.RULES, battle, 0, id -> false).contains(last));
		assertTrue(Battles.front(scene.state, BattleScene.RULES, battle, 0, last.id::equals).contains(last));
	}

	@Test
	void neutralArmyStaysOut() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 6);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 6);
		scene.army("Corvo", BattleScene.SWORDSMAN, 6);
		Wars.declare(scene.state, scene.state.kingdoms.get(0), scene.state.kingdoms.get(1), "land", 0);
		Battle battle = scene.battle(first, second, 0);
		assertEquals(List.of(first.id), battle.sides.get(0).armyIds());
		assertEquals(List.of(second.id), battle.sides.get(1).armyIds());
	}

	@Test
	void alliesFightOnOneSide() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 6);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 6);
		Army third = scene.army("Corvo", BattleScene.SWORDSMAN, 6);
		Kingdom brenn = scene.state.kingdoms.get(1);
		Kingdom corvo = scene.state.kingdoms.get(2);
		brenn.relations.put(corvo.id, 80);
		corvo.relations.put(brenn.id, 80);
		Wars.declare(scene.state, scene.state.kingdoms.get(0), brenn, "land", 0);
		Battle battle = scene.battle(first, second, 0);
		assertEquals(List.of(second.id, third.id), battle.sides.get(1).armyIds());
		assertFalse(Battles.join(scene.state, battle, third));
	}

	@Test
	void airUnitIsHitOnlyByWeaponsThatReachAir() {
		Kingdom arden = scene.scene.kingdom("Arden", 40);
		Army aircraft = scene.army(arden, BattleScene.SWORDSMAN, 0);
		scene.craft(aircraft, "testpack:test_aircraft", 0);
		Army swords = scene.army("Brenn", BattleScene.SWORDSMAN, 12);
		Battle battle = scene.battle(aircraft, swords, 0);
		battle.gap = 0;
		Battles.advance(scene.state, BattleScene.RULES, 20);
		assertTrue(scene.state.military.crafts.getFirst().partHealth.isEmpty());
		scene.add(swords, BattleScene.ARCHER, 12);
		Battles.advance(scene.state, BattleScene.RULES, 40);
		assertFalse(scene.state.military.crafts.stream().anyMatch(c -> c.partHealth.isEmpty()));
	}

	@Test
	void aBrokenCitizenIsStillASoldier() {
		Army first = scene.army("Arden", BattleScene.SWORDSMAN, 12);
		Army second = scene.army("Brenn", BattleScene.SWORDSMAN, 60);
		scene.finish(scene.battle(first, second, 0), LONG);
		assertEquals(BattleScene.soldiers(first).size() + BattleScene.soldiers(second).size(), scene.state.villages.stream()
			.flatMap(v -> v.citizens.stream()).filter(Citizen::soldier).filter(c -> !c.dead).count());
	}

	@Test
	void usedBudgetLetsTheBattleContinueLater() {
		Battle battle = scene.battle(scene.army("Arden", BattleScene.SWORDSMAN, 12),
			scene.army("Brenn", BattleScene.SWORDSMAN, 12), 0);
		CivWorldState whole = scene.state.copy();
		Battles.advance(scene.state, BattleScene.RULES, 30, WorkBudget.ofFighterSteps(0));
		assertEquals(0, battle.doneStep);
		Battles.advance(scene.state, BattleScene.RULES, 30);
		Battles.advance(whole, BattleScene.RULES, 30);
		assertEquals(whole, scene.state);
	}
}
