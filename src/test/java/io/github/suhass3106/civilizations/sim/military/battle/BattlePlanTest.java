package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.tactic.Commander;
import io.github.suhass3106.civilizations.sim.military.tactic.KnownBattlefield;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BattlePlanTest {
	private static final Path FOLDER = Path.of("src/main/resources/data/civilizations/civ_strategy");
	private static final List<String> OLD = List.of("hold_the_line", "all_out_charge", "flank", "harass",
		"feigned_retreat", "ambush", "fighting_retreat");
	private static final List<String> PLANS = List.of("bombard_then_attack", "front_and_side",
		"air_strike_then_march", "scout_bombard_land_camp");
	private static final Map<String, Strategy> STRATEGIES = Stream.concat(OLD.stream(), PLANS.stream())
		.map(BattlePlanTest::load).collect(Collectors.toMap(Strategy::id, Function.identity()));

	private final BattleScene scene = new BattleScene();
	private final Army own = scene.army("Arden", BattleScene.SWORDSMAN, 24);
	private final Army enemy = scene.army("Brenn", BattleScene.SWORDSMAN, 24);
	private Battle battle;

	private static Strategy load(String name) {
		return ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, TestCatalogs.json(FOLDER.resolve(name + ".json")))
			.getOrThrow();
	}

	private static DataResult<Strategy> read(String json) {
		return ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
	}

	private Kingdom king() {
		return scene.state.kingdoms.stream().filter(k -> k.id == own.kingdomId).findFirst().orElseThrow();
	}

	private void fight(double gap) {
		own.squads.forEach(squad -> put(squad, 0));
		enemy.squads.forEach(squad -> put(squad, gap));
		enemy.garrison = true;
		battle = scene.battle(own, enemy, 0);
		battle.gap = gap;
	}

	private static void put(Squad squad, double east) {
		squad.members.forEach(soldier -> soldier.position = ArmyScene.PLACE.add(new Vec3d(east, 0, 0)));
	}

	private void learnEverything() {
		ResearchState research = scene.state.military.research.computeIfAbsent(own.kingdomId, id -> new ResearchState());
		STRATEGIES.values().forEach(strategy -> research.finished.add(strategy.topic()));
	}

	private void select(String id) {
		learnEverything();
		assertEquals(Optional.empty(),
			Strategies.select(scene.state, BattleScene.RULES.catalog(), STRATEGIES.get(id), own));
	}

	private void follow(long tick) {
		Strategies.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, tick, 20);
	}

	private void decide(long tick) {
		Commander.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, PlayerPlaces.NOBODY, tick, 20);
	}

	private List<String> possible() {
		KnownBattlefield known = KnownBattlefield.of(scene.state, battle, own, BattleScene.RULES.catalog());
		return Commander.ranked(scene.state, BattleScene.RULES.catalog(), STRATEGIES, Personality.AGGRESSIVE, own, known)
			.map(Strategy::id).toList();
	}

	private int phase() {
		return own.tactic.progress().orElseThrow().phase();
	}

	@Test
	void phaseEndsWithItsCondition() {
		scene.craft(own, "civilizations:cannon", 10);
		fight(60);
		select("bombard_then_attack");
		follow(0);
		assertEquals(0, phase());
		assertEquals(Order.HOLD, own.squads.getFirst().order.type());
		battle.gap = 10;
		follow(1200 - 1200 % 20);
		assertEquals(1, phase());
		assertEquals(Order.ATTACK, own.squads.getFirst().order.type());
	}

	@Test
	void phaseEndsAfterItsMaximumTime() {
		scene.craft(own, "civilizations:cannon", 10);
		fight(60);
		select("bombard_then_attack");
		follow(0);
		assertEquals(0, phase());
		follow(1200);
		assertEquals(1, phase());
	}

	@Test
	void sideArrivesAndTheTwoGroupsAttack() {
		fight(60);
		select("front_and_side");
		follow(0);
		assertEquals(0, phase());
		assertTrue(own.squads.stream().anyMatch(squad -> squad.order.type().equals(Order.MOVE)));
		for (Squad squad : own.squads) {
			Vec3d target = ((OrderTarget.Place) squad.order.target()).position();
			squad.members.forEach(soldier -> soldier.position = target);
		}
		follow(200);
		assertEquals(1, phase());
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.ATTACK)));
	}

	@Test
	void failedPhaseSelectsANewPlan() {
		Squad gun = scene.craft(own, "civilizations:cannon", 10);
		king().personality = Personality.AGGRESSIVE;
		fight(60);
		learnEverything();
		assertTrue(possible().contains("bombard_then_attack"));
		select("bombard_then_attack");
		gun.members.clear();
		follow(0);
		assertTrue(own.tactic.hasFailed());
		decide(20);
		assertNotEquals("bombard_then_attack", own.strategyId);
		assertFalse(own.tactic.hasFailed());
	}

	@Test
	void planWithoutTheNecessaryUnitsIsNotSelected() {
		fight(60);
		learnEverything();
		assertFalse(possible().contains("bombard_then_attack"));
		assertFalse(possible().contains("air_strike_then_march"));
		assertTrue(possible().contains("front_and_side"));
	}

	@Test
	void badScoreMeansHoldOrRetreat() {
		Strategy bad = read("{\"id\":\"bad\",\"steps\":[{\"group\":\"all\",\"action\":\"charge\"}],"
			+ "\"appeal\":{\"aggressive\":0.1,\"trader\":0.1,\"defensive\":0.1}}").getOrThrow();
		fight(60);
		Commander.step(scene.state, BattleScene.RULES.catalog(), Map.of("bad", bad), PlayerPlaces.NOBODY, 0, 20);
		assertEquals(Army.NO_STRATEGY, own.strategyId);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.HOLD)));
		own.squads.stream().flatMap(squad -> squad.members.stream()).forEach(soldier -> soldier.healthPart = 0.5);
		Commander.step(scene.state, BattleScene.RULES.catalog(), Map.of("bad", bad), PlayerPlaces.NOBODY, 0, 20);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.RETREAT)));
	}

	@Test
	void planUsesOnlyKnownEnemies() {
		fight(60);
		scene.add(enemy, BattleScene.SWORDSMAN, 240);
		List<Integer> hidden = enemy.squads.stream().skip(2).map(squad -> squad.id).toList();
		battle.sides.set(1, new BattleSide(List.of(enemy.id), hidden));
		select("front_and_side");
		follow(0);
		assertFalse(own.tactic.hasFailed());
		battle.sides.set(1, new BattleSide(List.of(enemy.id), List.of()));
		follow(200);
		assertTrue(own.tactic.hasFailed());
	}

	@Test
	void oldStrategyFilesStillWork() {
		OLD.forEach(name -> assertTrue(STRATEGIES.get(name).plan().isEmpty(), name));
		PLANS.forEach(name -> assertFalse(STRATEGIES.get(name).plan().isEmpty(), name));
		fight(60);
		select("all_out_charge");
		follow(0);
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.ATTACK)));
	}

	@Test
	void playerOrderWinsAgainstThePlan() {
		fight(60);
		select("front_and_side");
		Order order = Order.of(Order.HOLD, new OrderTarget.Place(ArmyScene.PLACE),
			new Order.Giver(own.kingdomId, Optional.of(new PlayerRef(new UUID(3, 4))), Role.RULER),
			scene.state.lastTick + 1);
		own.squads.getFirst().order = order;
		follow(0);
		assertEquals(order, own.squads.getFirst().order);
	}

	@Test
	void unknownConditionIsReported() {
		String json = "{\"id\":\"new\",\"phases\":[{\"id\":\"one\",\"tasks\":{\"all\":\"hold\"},"
			+ "\"done\":[{\"kind\":\"full_moon\"}],\"maximum_ticks\":20}]}";
		String message = read(json).error().orElseThrow().message();
		assertTrue(message.contains("full_moon"), message);
		assertTrue(read(json.replace("full_moon", "never").replace("hold", "dance")).error().isPresent());
		assertTrue(read("{\"id\":\"empty\"}").error().isPresent());
	}
}
