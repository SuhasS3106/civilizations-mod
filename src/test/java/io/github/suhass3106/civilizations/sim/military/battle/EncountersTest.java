package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.Rest;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class EncountersTest {
	private static final Garrison.Units GUARDS = new Garrison.Units(BattleScene.SWORDSMAN, BattleScene.ARCHER);

	private final ArmyScene armies = new ArmyScene();
	private final BattleScene scene = new BattleScene(armies);
	private final CivWorldState state = scene.state;
	private final Kingdom arden = armies.kingdom("Arden", 60);
	private final Kingdom brenn = armies.kingdom("Brenn", 60);

	private void war() {
		Wars.declare(state, arden, brenn, "test", 0);
	}

	private static void put(Army army, Vec3d place) {
		army.squads.forEach(squad -> squad.members.forEach(soldier -> soldier.position = place));
	}

	private Vec3d town(Kingdom kingdom) {
		Village village = armies.capital(kingdom);
		return new Vec3d(village.centre.x(), village.centre.y(), village.centre.z());
	}

	private void guards(Kingdom kingdom, int count) {
		armies.capital(kingdom).citizens.stream().filter(Citizen::civilianAdult).limit(count).toList()
			.forEach(citizen -> citizen.job = Job.GUARD);
	}

	private void step() {
		Encounters.step(state, BattleScene.RULES, GUARDS, 1);
	}

	@Test
	void enemyArmiesThatMeetStartABattle() {
		scene.army(arden, BattleScene.SWORDSMAN, 12);
		put(scene.army(brenn, BattleScene.SWORDSMAN, 12), ArmyScene.PLACE.add(new Vec3d(30, 0, 0)));
		war();
		step();
		step();
		assertEquals(1, state.military.battles.size());
	}

	@Test
	void ordersCarryTheTickOfTheirStep() {
		Army army = scene.army(arden, BattleScene.SWORDSMAN, 12);
		put(scene.army(brenn, BattleScene.SWORDSMAN, 12), ArmyScene.PLACE.add(new Vec3d(30, 0, 0)));
		war();
		state.lastTick = 7;
		step();
		assertEquals(FarBattle.STEP_TICKS, army.squads.getFirst().order.tick());
	}

	@Test
	void farArmiesAndArmiesAtPeaceDoNotFight() {
		scene.army(arden, BattleScene.SWORDSMAN, 12);
		Army enemy = scene.army(brenn, BattleScene.SWORDSMAN, 12);
		step();
		assertTrue(state.military.battles.isEmpty(), "there is peace");
		put(enemy, ArmyScene.PLACE.add(new Vec3d(200, 0, 0)));
		war();
		step();
		assertTrue(state.military.battles.isEmpty(), "the enemy is too far");
	}

	@Test
	void guardsDefendTheirTownWithNoPlayerNear() {
		guards(brenn, 6);
		put(scene.army(arden, BattleScene.SWORDSMAN, 12), town(brenn));
		war();
		step();
		assertEquals(1, state.military.battles.size());
		Army garrison = Garrison.find(state, brenn.capitalId).orElseThrow();
		assertTrue(Battles.battleOf(state, garrison.id).isPresent(), "the guards fight");
	}

	@Test
	void townWithNoGuardsHasNoBattle() {
		put(scene.army(arden, BattleScene.SWORDSMAN, 12), town(brenn));
		war();
		step();
		assertTrue(state.military.battles.isEmpty());
	}

	@Test
	void secondArmyJoinsTheBattle() {
		scene.army(arden, BattleScene.SWORDSMAN, 12);
		scene.army(brenn, BattleScene.SWORDSMAN, 12);
		war();
		step();
		Army late = scene.army(arden, BattleScene.SWORDSMAN, 12);
		step();
		assertEquals(1, state.military.battles.size());
		assertTrue(Battles.battleOf(state, late.id).isPresent(), "the late army joins");
	}

	@Test
	void armyInTheNetherDoesNotJoinABattleAtItsPortal() {
		scene.army(arden, BattleScene.SWORDSMAN, 12);
		scene.army(brenn, BattleScene.SWORDSMAN, 12);
		Army traveller = scene.army(arden, BattleScene.SWORDSMAN, 12);
		March.Leg road = new March.Leg(ArmyScene.PLACE.add(new Vec3d(100, 0, 0)), 1);
		traveller.march = new March(ArmyScene.PLACE, List.of(March.Leg.portal(ArmyScene.PLACE, 1), road), 0);
		war();
		step();
		assertEquals(1, state.military.battles.size());
		assertTrue(Battles.battleOf(state, traveller.id).isEmpty());
	}

	@Test
	void beatenArmyStopsAndRestsBeforeItFightsAgain() {
		Army small = scene.army(arden, BattleScene.SWORDSMAN, 4);
		scene.army(brenn, BattleScene.SWORDSMAN, 24);
		small.march = March.straight(ArmyScene.PLACE, town(brenn), 1);
		war();
		step();
		scene.finish(state.military.battles.getFirst(), 4000);
		assertNull(small.march, "the beaten army stops");
		step();
		assertTrue(state.military.battles.isEmpty(), "the beaten army does not fight at once");
	}

	@Test
	void restRepairsMoraleAndCallsTheBrokenSoldiersBack() {
		Army army = scene.army(arden, BattleScene.SWORDSMAN, 4);
		Soldier soldier = army.squads.getFirst().members.getFirst();
		army.squads.getFirst().morale = 10;
		soldier.state = SoldierState.BROKEN;
		Rest.daily(state);
		assertEquals(25, army.squads.getFirst().morale, 0.01);
		assertEquals(SoldierState.BROKEN, soldier.state);
		Rest.daily(state);
		assertEquals(SoldierState.READY, soldier.state);
	}

	@Test
	void hungryArmyDoesNotRest() {
		Army army = scene.army(arden, BattleScene.SWORDSMAN, 4);
		army.squads.getFirst().morale = 10;
		army.hungryTicks = 100;
		Rest.daily(state);
		assertEquals(10, army.squads.getFirst().morale, 0.01);
	}
}
