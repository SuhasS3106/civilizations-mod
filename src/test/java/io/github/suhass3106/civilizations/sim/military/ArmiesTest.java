package io.github.suhass3106.civilizations.sim.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArmiesTest {
	private final ArmyScene scene = new ArmyScene();
	private final Kingdom kingdom = scene.kingdom("Arden", 20);
	private final Village capital = scene.capital(kingdom);

	private void step() {
		new Simulation(SimConfig.defaults()).advance(scene.state, scene.state.lastTick + Simulation.STEP_TICKS);
	}

	@Test
	void aCitizenIsInOneSquadOnly() {
		Squad first = scene.squad(kingdom, 1);
		Squad second = scene.squad(kingdom, 0);
		SoldierId id = first.members.getFirst().id;
		assertTrue(Armies.enlist(scene.state, second.id, id, ArmyScene.SWORDSMAN).isEmpty());
		assertTrue(second.members.isEmpty());
		assertEquals(first, Armies.squadOf(scene.state, id).orElseThrow());
	}

	@Test
	void squadRefusesAThirteenthSoldier() {
		Squad squad = scene.squad(kingdom, 12);
		assertTrue(Armies.enlist(scene.state, squad.id, scene.id(capital, 12), ArmyScene.SWORDSMAN).isEmpty());
		assertEquals(12, squad.members.size());
		assertNotEquals(Job.SOLDIER, capital.citizens.get(12).job);
	}

	@Test
	void childrenAreRefused() {
		Squad squad = scene.squad(kingdom, 0);
		capital.citizens.getFirst().child = true;
		assertTrue(Armies.enlist(scene.state, squad.id, scene.id(capital, 0), ArmyScene.SWORDSMAN).isEmpty());
	}

	@Test
	void deadCitizenLeavesItsSquad() {
		Squad squad = scene.squad(kingdom, 5);
		capital.citizens.get(2).dead = true;
		step();
		assertEquals(4, squad.members.size());
		assertTrue(squad.member(scene.id(capital, 2)).isEmpty());
	}

	@Test
	void citizenThatLeavesTheTownLeavesItsSquad() {
		Squad squad = scene.squad(kingdom, 5);
		capital.citizens.remove(3);
		step();
		assertEquals(4, squad.members.size());
	}

	@Test
	void deadLeaderIsReplacedByTheLongestService() {
		Squad squad = scene.squad(kingdom, 5);
		assertEquals(scene.id(capital, 0), squad.leader);
		capital.citizens.get(0).dead = true;
		step();
		assertEquals(scene.id(capital, 1), squad.leader);
	}

	@Test
	void aVillageThatJoinsADifferentKingdomKeepsItsSoldiers() {
		Kingdom other = scene.kingdom("Brenn", 3);
		Village town = scene.village(kingdom, 4);
		Squad squad = scene.squad(kingdom, 0);
		SoldierId id = scene.id(town, 0);
		Armies.enlist(scene.state, squad.id, id, ArmyScene.SWORDSMAN).orElseThrow();
		Kingdoms.addVillage(scene.state, other, town);
		step();
		assertEquals(id, squad.members.getFirst().id);
		assertEquals(town.citizens.getFirst(), Armies.citizen(scene.state, id).orElseThrow());
	}

	@Test
	void endOfAKingdomRemovesItsArmies() {
		Kingdom other = scene.kingdom("Brenn", 8);
		Squad mine = scene.squad(kingdom, 3);
		Squad lost = scene.squad(other, 3);
		scene.state.military.crafts.add(new Craft(90, "Ram", "test:ram", other.id, CraftMotion.at(ArmyScene.PLACE, 0)));
		int attacker = Armies.ofSquad(scene.state, mine.id).orElseThrow().id;
		int defender = Armies.ofSquad(scene.state, lost.id).orElseThrow().id;
		scene.state.military.battles.add(new Battle(91, new BattleSide(List.of(attacker), List.of()),
			new BattleSide(List.of(defender), List.of()), ArmyScene.PLACE, 0, 1));
		scene.state.kingdoms.remove(other);
		Armies.removeDeadLinks(scene.state);
		assertEquals(List.of(kingdom.id), scene.state.military.armies.stream().map(a -> a.kingdomId).toList());
		assertTrue(scene.state.military.crafts.isEmpty());
		assertTrue(scene.state.military.battles.isEmpty());
		assertTrue(scene.capital(kingdom).citizens.stream().anyMatch(Citizen::soldier));
		assertTrue(scene.state.villages.get(1).citizens.stream().noneMatch(Citizen::soldier));
	}

	@Test
	void theMiddleOfAnArmyIsTheMiddleOfAllItsSoldiers() {
		Army army = Armies.ofSquad(scene.state, scene.squad(kingdom, 2).id).orElseThrow();
		Squad second = Armies.addSquad(scene.state, army, ArmyScene.SWORDSMAN, ArmyScene.PLACE);
		Armies.enlist(scene.state, second.id, scene.id(capital, 2), ArmyScene.SWORDSMAN);
		Armies.enlist(scene.state, second.id, scene.id(capital, 3), ArmyScene.SWORDSMAN);
		army.squads.getFirst().members.forEach(soldier -> soldier.position = new Vec3d(0, 64, 0));
		second.members.forEach(soldier -> soldier.position = new Vec3d(10, 64, 0));
		assertEquals(4, Armies.soldiers(army).size());
		assertEquals(new Vec3d(5, 64, 0), Armies.middle(army).orElseThrow());
	}

	@Test
	void anArmyWithNoSoldierHasNoMiddle() {
		assertTrue(Armies.middle(Armies.create(scene.state, kingdom.id, "Empty")).isEmpty());
	}

	@Test
	void releasedSoldierIsACivilianAgain() {
		Squad squad = scene.squad(kingdom, 5);
		SoldierId id = scene.id(capital, 0);
		Armies.release(scene.state, id);
		assertEquals(4, squad.members.size());
		assertEquals(Job.IDLE, capital.citizens.getFirst().job);
		assertTrue(Armies.soldier(scene.state, id).isEmpty());
	}

	@Test
	void crewAndGeneralLoseADeadSoldier() {
		Squad squad = scene.squad(kingdom, 2);
		SoldierId id = scene.id(capital, 0);
		Army army = Armies.ofSquad(scene.state, squad.id).orElseThrow();
		army.general = id;
		Craft craft = new Craft(90, "Ram", "test:ram", kingdom.id, CraftMotion.at(ArmyScene.PLACE, 0));
		craft.crew.put("driver", id);
		scene.state.military.crafts.add(craft);
		squad.crafts.addAll(List.of(90, 77));
		squad.members.getFirst().state = SoldierState.DEAD;
		Armies.removeDeadLinks(scene.state);
		assertNull(army.general);
		assertTrue(craft.crew.isEmpty());
		assertEquals(List.of(90), squad.crafts);
	}

	@Test
	void jobAssignerKeepsSoldiers() {
		scene.squad(kingdom, 6);
		capital.jobTargets.put(Job.FARMER, 20);
		capital.citizens.getFirst().jobOverride = Job.BUILDER;
		JobAssigner.assign(capital);
		assertEquals(6, capital.citizens.stream().filter(c -> c.job == Job.SOLDIER).count());
		assertEquals(14, capital.citizens.stream().filter(c -> c.job == Job.FARMER).count());
		assertFalse(JobAssigner.allowed(capital.citizens.get(1), Job.SOLDIER));
	}

	@Test
	void soldiersEat() {
		long before = DailyStep.foodConsumption(capital, SimConfig.defaults());
		scene.squad(kingdom, 6);
		assertEquals(before, DailyStep.foodConsumption(capital, SimConfig.defaults()));
	}
}
