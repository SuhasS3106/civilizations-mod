package io.github.suhass3106.civilizations.sim.military.battle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarDifficulty;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.tactic.Commander;
import io.github.suhass3106.civilizations.sim.military.tactic.KnownBattlefield;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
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

class CommanderTest {
	private static final Path FOLDER = Path.of("src/main/resources/data/civilizations/civ_strategy");
	private static final PlayerRef PLAYER = new PlayerRef(new UUID(3, 4));
	private static final Map<String, Strategy> STRATEGIES = Stream.of("hold_the_line", "all_out_charge", "flank",
			"harass", "feigned_retreat", "ambush", "fighting_retreat")
		.map(name -> ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE,
			TestCatalogs.json(FOLDER.resolve(name + ".json"))).getOrThrow())
		.collect(Collectors.toMap(Strategy::id, Function.identity()));

	private final BattleScene scene = new BattleScene();
	private final Army own = scene.army("Arden", BattleScene.SWORDSMAN, 24);
	private PlayerPlaces players = PlayerPlaces.NOBODY;

	private Kingdom king() {
		return scene.state.kingdoms.stream().filter(k -> k.id == own.kingdomId).findFirst().orElseThrow();
	}

	private Army fight(int enemies) {
		Army enemy = scene.army("Brenn", BattleScene.SWORDSMAN, enemies);
		enemy.garrison = true;
		scene.battle(own, enemy, 0);
		return enemy;
	}

	private void learnEverything() {
		ResearchState research = scene.state.military.research
			.computeIfAbsent(own.kingdomId, id -> new ResearchState());
		STRATEGIES.values().forEach(strategy -> research.finished.add(strategy.topic()));
	}

	private void decide() {
		Commander.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, players, 0, 20);
	}

	private void holds(Army army) {
		army.squads.forEach(squad -> squad.order =
			Order.of(Order.HOLD, squad.order.target(), Order.Giver.NOBODY, 0));
	}

	@Test
	void aggressiveCharges() {
		king().personality = Personality.AGGRESSIVE;
		learnEverything();
		fight(24);
		decide();
		assertEquals("all_out_charge", own.strategyId);
	}

	@Test
	void armiesOfABrainTestGetNoOrdersFromTheKing() {
		king().personality = Personality.DEFENSIVE;
		learnEverything();
		fight(240);
		scene.state.military.armiesOfTheLastTest.add(own.id);
		List<Order> before = own.squads.stream().map(squad -> squad.order).toList();
		decide();
		assertEquals(before, own.squads.stream().map(squad -> squad.order).toList());
		scene.state.military.armiesOfTheLastTest.clear();
		decide();
		assertNotEquals(before, own.squads.stream().map(squad -> squad.order).toList());
	}

	@Test
	void carefulHolds() {
		king().personality = Personality.DEFENSIVE;
		learnEverything();
		fight(24);
		decide();
		assertEquals("hold_the_line", own.strategyId);
	}

	@Test
	void cleverAmbushesWhenTheTopicIsKnown() {
		king().personality = Personality.TRADER;
		fight(24);
		decide();
		assertEquals("hold_the_line", own.strategyId);
		Strategies.clear(own);
		learnEverything();
		decide();
		assertEquals("ambush", own.strategyId);
	}

	@Test
	void waitingStopsWhenTheEnemyDoesNotCome() {
		king().personality = Personality.DEFENSIVE;
		Army enemy = fight(24);
		decide();
		holds(enemy);
		decide();
		assertFalse(STRATEGIES.get(own.strategyId).appeal().waits());
	}

	@Test
	void failingStrategyChanges() {
		king().personality = Personality.AGGRESSIVE;
		fight(24);
		decide();
		String first = own.strategyId;
		decide();
		assertEquals(first, own.strategyId, "it does not change without a cause");
		own.squads.stream().flatMap(squad -> squad.members.stream()).forEach(soldier -> soldier.healthPart = 0.6);
		decide();
		assertNotEquals(first, own.strategyId);
	}

	@Test
	void hopelessBattleRetreats() {
		fight(96);
		decide();
		assertTrue(own.squads.stream().allMatch(squad -> squad.order.type().equals(Order.RETREAT)));
		assertNull(own.tactic);
	}

	@Test
	void unseenReserveIsNotUsed() {
		Army enemy = fight(48);
		Battle battle = scene.state.military.battles.getFirst();
		int hidden = enemy.squads.getLast().id;
		battle.sides.set(1, new BattleSide(List.of(enemy.id), List.of(hidden)));
		KnownBattlefield known = KnownBattlefield.of(scene.state, battle, own, BattleScene.RULES.catalog());
		assertEquals(36, known.enemy(), 1e-6);
		assertEquals(24, known.own(), 1e-6);
	}

	@Test
	void onlyTheArmyOfAnOfflinePlayerGetsACommander() {
		king().rulers.add(PLAYER);
		fight(24);
		players = player -> Optional.of(own.squads.getFirst().members.getFirst().position);
		decide();
		assertEquals(Army.NO_STRATEGY, own.strategyId);
		players = PlayerPlaces.NOBODY;
		decide();
		assertEquals("hold_the_line", own.strategyId);
	}

	@Test
	void anOnlineGeneralKeepsTheCommandButAMemberDoesNot() {
		king().rulers.add(PLAYER);
		PlayerRef helper = new PlayerRef(new UUID(0, 77));
		fight(24);
		var place = own.squads.getFirst().members.getFirst().position;
		players = player -> player.equals(helper) ? Optional.of(place) : Optional.empty();
		Roles.appoint(scene.state, new Appointment(own.kingdomId, helper, Role.GENERAL, Optional.empty()));
		decide();
		assertEquals(Army.NO_STRATEGY, own.strategyId);
		Roles.appoint(scene.state, new Appointment(own.kingdomId, helper, Role.MEMBER, Optional.empty()));
		decide();
		assertEquals("hold_the_line", own.strategyId);
	}

	@Test
	void strategyOfThePlayerStays() {
		king().rulers.add(PLAYER);
		fight(24);
		Strategies.select(scene.state, BattleScene.RULES.catalog(), STRATEGIES.get("all_out_charge"), own);
		decide();
		assertEquals("all_out_charge", own.strategyId);
	}

	@Test
	void playerOrderReplacesTheCommander() {
		king().personality = Personality.AGGRESSIVE;
		fight(24);
		decide();
		Order order = Order.of(Order.HOLD, new OrderTarget.Place(own.squads.getFirst().members.getFirst().position),
			new Order.Giver(own.kingdomId, Optional.of(PLAYER), Role.RULER), scene.state.lastTick + 1);
		own.squads.getFirst().order = order;
		Strategies.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, 0, 20);
		assertEquals(order, own.squads.getFirst().order);
	}

	@Test
	void strategyEndsWithTheBattle() {
		fight(24);
		decide();
		scene.state.military.battles.clear();
		decide();
		assertEquals(Army.NO_STRATEGY, own.strategyId);
	}

	@Test
	void easyCommanderTakesTheSecondStrategy() {
		WarDifficulty.EASY.set(scene.state);
		king().personality = Personality.AGGRESSIVE;
		learnEverything();
		fight(24);
		decide();
		assertNotEquals("all_out_charge", own.strategyId);
		assertNotEquals(Army.NO_STRATEGY, own.strategyId);
		Strategies.clear(own);
		Commander.step(scene.state, BattleScene.RULES.catalog(),
			Map.of("hold_the_line", STRATEGIES.get("hold_the_line")), players, 0, 20);
		assertEquals("hold_the_line", own.strategyId);
	}

	@Test
	void hardCommanderDecidesMoreOften() {
		WarDifficulty.HARD.set(scene.state);
		king().personality = Personality.AGGRESSIVE;
		fight(24);
		scene.state.military.battles.getFirst().near = true;
		decide();
		String first = own.strategyId;
		own.squads.stream().flatMap(squad -> squad.members.stream()).forEach(soldier -> soldier.healthPart = 0.5);
		Commander.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, players, 60, 20);
		assertNotEquals(first, own.strategyId);
	}

	@Test
	void knownBattlefieldIsTheSameAtEachDifficulty() {
		fight(24);
		Battle battle = scene.state.military.battles.getFirst();
		WarDifficulty.EASY.set(scene.state);
		KnownBattlefield easy = KnownBattlefield.of(scene.state, battle, own, BattleScene.RULES.catalog());
		WarDifficulty.NORMAL.set(scene.state);
		KnownBattlefield normal = KnownBattlefield.of(scene.state, battle, own, BattleScene.RULES.catalog());
		WarDifficulty.HARD.set(scene.state);
		KnownBattlefield hard = KnownBattlefield.of(scene.state, battle, own, BattleScene.RULES.catalog());
		assertEquals(normal, easy);
		assertEquals(normal, hard);
	}

	@Test
	void armyOfAnOfflinePlayerIsNormal() {
		king().rulers.add(PLAYER);
		king().personality = Personality.DEFENSIVE;
		WarDifficulty.HARD.set(scene.state);
		fight(24);
		scene.state.military.battles.getFirst().near = true;
		decide();
		String first = own.strategyId;
		own.squads.stream().flatMap(squad -> squad.members.stream()).forEach(soldier -> soldier.healthPart = 0.5);
		Commander.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, players, 60, 20);
		assertEquals(first, own.strategyId);
		Commander.step(scene.state, BattleScene.RULES.catalog(), STRATEGIES, players, 100, 20);
		assertNotEquals(first, own.strategyId);
	}
}
