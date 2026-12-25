package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.tactic.BattlefieldView;
import io.github.suhass3106.civilizations.sim.military.tactic.Condition;
import io.github.suhass3106.civilizations.sim.military.tactic.Generals;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.tactic.StrategyStep;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StrategiesTest {
	private static final Path STRATEGIES = Path.of("src/main/resources/data/civilizations/civ_strategy");
	private static final List<String> ALL = List.of("hold_the_line", "all_out_charge", "flank", "harass",
		"feigned_retreat", "ambush", "fighting_retreat");

	private final BattleScene scene = new BattleScene();
	private final Army own = scene.army("Arden", BattleScene.SWORDSMAN, 36);
	private final Army enemy = scene.army("Brenn", BattleScene.SWORDSMAN, 24);

	private static Strategy strategy(String name) {
		return ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, TestCatalogs.json(STRATEGIES.resolve(name + ".json")))
			.getOrThrow();
	}

	private static void put(Squad squad, double x) {
		squad.members.forEach(soldier -> soldier.position = new Vec3d(x, 64, 0));
	}

	private Battle near(double distance) {
		own.squads.forEach(squad -> put(squad, 0));
		enemy.squads.forEach(squad -> put(squad, distance));
		Battle battle = scene.battle(own, enemy, 0);
		battle.near = true;
		return battle;
	}

	private void learn(String topic) {
		scene.state.military.research.computeIfAbsent(own.kingdomId, id -> new ResearchState()).finished.add(topic);
	}

	private void select(Strategy strategy) {
		learn(strategy.topic());
		assertEquals(Optional.empty(), Strategies.select(scene.state, BattleScene.RULES.catalog(), strategy, own));
	}

	private void step(Strategy strategy, long tick) {
		BattlefieldView view = BattlefieldView.of(scene.state, own, BattleScene.RULES.catalog());
		Strategies.step(strategy, own, view, tick).forEach(given -> own.squads.stream()
			.filter(squad -> squad.id == given.squadId()).forEach(squad -> squad.order = given.order()));
	}

	private static Vec3d place(Squad squad) {
		return ((OrderTarget.Place) squad.order.target()).position();
	}

	@Test
	void everyStrategyLoads() {
		ALL.forEach(name -> assertEquals(name, strategy(name).id()));
	}

	@Test
	void strategyWithoutItsTopicIsRefused() {
		assertEquals(Optional.of(Strategies.LOCKED),
			Strategies.select(scene.state, BattleScene.RULES.catalog(), strategy("flank"), own));
		assertEquals(Army.NO_STRATEGY, own.strategyId);
	}

	@Test
	void chargeSelectsTheWeakestPlace() {
		near(30);
		Squad weak = enemy.squads.getLast();
		put(weak, 60);
		weak.members.forEach(soldier -> soldier.healthPart = 0.2);
		select(strategy("all_out_charge"));
		step(strategy("all_out_charge"), 10);
		own.squads.forEach(squad -> {
			assertEquals(Order.ATTACK, squad.order.type());
			assertEquals(60, place(squad).x(), 1e-6);
		});
	}

	@Test
	void flankHoldsWithOneGroup() {
		near(40);
		select(strategy("flank"));
		step(strategy("flank"), 10);
		assertTrue(own.squads.stream().anyMatch(squad -> squad.order.type().equals(Order.HOLD)));
		Squad side = own.squads.stream().filter(squad -> squad.order.type().equals(Order.MOVE)).findFirst().orElseThrow();
		assertEquals(Strategies.AROUND, side.order.formation());
		assertTrue(Math.abs(place(side).z()) > 20);
	}

	@Test
	void sideGroupAttacksWhenItArrives() {
		near(40);
		select(strategy("flank"));
		step(strategy("flank"), 10);
		Squad side = own.squads.stream().filter(squad -> squad.order.type().equals(Order.MOVE)).findFirst().orElseThrow();
		Vec3d arrived = place(side);
		side.members.forEach(soldier -> soldier.position = arrived);
		double before = enemy.squads.getFirst().morale;
		step(strategy("flank"), 20);
		assertEquals(Order.ATTACK, side.order.type());
		assertTrue(enemy.squads.getFirst().morale < before);
	}

	@Test
	void feignedRetreatTurnsWhenFollowed() {
		near(30);
		Strategy strategy = strategy("feigned_retreat");
		select(strategy);
		step(strategy, 10);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.MOVE)));
		assertTrue(place(own.squads.getFirst()).x() < -10);
		step(strategy, 100);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.MOVE)));
		enemy.squads.forEach(squad -> put(squad, 8));
		step(strategy, 120);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.ATTACK)));
	}

	@Test
	void ambushWaitsUntilTheEnemyIsNear() {
		near(60);
		Strategy strategy = strategy("ambush");
		select(strategy);
		step(strategy, 10);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.HOLD)
			&& squad.order.limits().fire() == Order.Fire.NEVER));
		enemy.squads.forEach(squad -> put(squad, 10));
		step(strategy, 20);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.ATTACK)));
	}

	@Test
	void takenSquadLeavesTheStrategyAndTheOthersContinue() {
		near(30);
		Strategy strategy = strategy("all_out_charge");
		select(strategy);
		Squad taken = own.squads.getFirst();
		Order order = Order.of(Order.HOLD, new OrderTarget.Place(new Vec3d(0, 64, 0)),
			new Order.Giver(own.kingdomId, Optional.of(new PlayerRef(new UUID(1, 2))), Role.RULER), 50);
		taken.order = order;
		step(strategy, 60);
		assertEquals(order, taken.order);
		assertFalse(own.tactic.parts().containsKey(taken.id));
		assertEquals(Order.ATTACK, own.squads.getLast().order.type());
	}

	@Test
	void unknownConditionHolds() {
		near(30);
		Strategy strategy = new Strategy("odd", Strategy.NO_TOPIC, List.of(
			new StrategyStep("all", StrategyStep.HOLD, new Condition("moon_is_full", 1)),
			new StrategyStep("all", StrategyStep.ATTACK, Condition.FOREVER)));
		select(strategy);
		step(strategy, 100_000);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.HOLD)));
	}

	@Test
	void deadGeneralCostsMoraleAndTheNextLeads() {
		Soldier best = own.squads.getFirst().members.get(3);
		best.experience = 50;
		Generals.step(scene.state);
		SoldierId first = own.general;
		assertEquals(best.id, first);
		double before = own.squads.getLast().morale;
		best.state = SoldierState.DEAD;
		Generals.step(scene.state);
		assertNotEquals(first, own.general);
		assertEquals(before - Generals.MORALE_OF_A_DEAD_GENERAL, own.squads.getLast().morale);
	}

	@Test
	void experiencedGeneralReactsFaster() {
		assertEquals(200, Generals.reactionTicks(0));
		assertEquals(40, Generals.reactionTicks(100));
	}

	@Test
	void mainGroupAttacksWhenFriendsFight() {
		near(40);
		select(strategy("flank"));
		step(strategy("flank"), 10);
		Squad side = own.squads.stream().filter(squad -> squad.order.type().equals(Order.MOVE)).findFirst().orElseThrow();
		side.report = new SquadReport(SquadReport.State.FIGHTING, "");
		step(strategy("flank"), 20);
		assertTrue(own.squads.stream().filter(squad -> squad != side)
			.allMatch(squad -> squad.order.type().equals(Order.ATTACK)));
	}
}
