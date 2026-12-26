package io.github.suhass3106.civilizations.sim.military.tactic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.ArmyLifeCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.FarBattle;
import io.github.suhass3106.civilizations.sim.military.battle.arena.CombinedArena;
import io.github.suhass3106.civilizations.sim.military.craft.CraftBuilding;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CombinedArenaTest {
	private static final int BATTLES = 400;
	private static final double WANTED_WINS = 0.65;
	private static final int MOST_STEPS = 1200;
	private static final int ADULTS = 160;
	private static final int AMMUNITION = 200;
	private static final Path STRATEGIES = Path.of("src/main/resources/data/civilizations/civ_strategy");
	private static final BattleRules RULES = new BattleRules(BattleScene.RULES.catalog(), BattleScene.RULES.calibration(),
		FarBattle.FRONT_LIMIT, Battles.SERVER_LIMIT, strategies());

	private static final List<UnitType> CRAFTS_OF_A_KING = RULES.catalog().units().stream()
		.filter(unit -> unit.isCraft() && Set.of("industrial", "machine").contains(unit.era()) && !unit.weapons().isEmpty()
			&& unit.ai().parameters().getOrDefault(CraftBuilding.KING_WANTS, 0.0) > 0)
		.sorted(Comparator.comparing(UnitType::id)).toList();

	private static Map<String, Strategy> strategies() {
		try (Stream<Path> files = Files.list(STRATEGIES)) {
			return files.sorted().map(file ->
					ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, TestCatalogs.json(file)).getOrThrow())
				.collect(Collectors.toMap(Strategy::id, Function.identity()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static final class Field {
		private final ArmyScene scene = new ArmyScene();
		private final CivWorldState state = scene.state;
		private final Battle battle;

		private Field(int seed) {
			for (int i = 0; i < seed; i++) {
				state.military.newId();
			}
			Army first = army("Arden");
			Army second = army("Brenn");
			Wars.declare(state, state.kingdoms.get(0), state.kingdoms.get(1), "test", 0);
			battle = Battles.start(state, RULES, first, second, ArmyScene.PLACE, 0);
		}

		private Army army(String name) {
			Kingdom kingdom = scene.kingdom(name, ADULTS);
			ResearchState research = state.military.research.computeIfAbsent(kingdom.id, id -> new ResearchState());
			RULES.strategies().values().forEach(strategy -> research.finished.add(strategy.topic()));
			Army army = Armies.create(state, kingdom.id, name);
			for (String unit : List.of("rifleman", "rifleman", "rifleman", "assault_infantry", "machine_gun")) {
				squad(army, "civilizations:" + unit, unit.equals("machine_gun") ? 4 : Squad.MAX_SOLDIERS);
			}
			for (UnitType unit : CRAFTS_OF_A_KING) {
				for (int i = 0; i < unit.ai().parameters().get(CraftBuilding.KING_WANTS); i++) {
					if (Missions.isAircraft(unit)) {
						support(kingdom, unit.id());
					} else {
						crewed(army, unit.id());
					}
				}
			}
			return army;
		}

		private Squad squad(Army army, String unit, int soldiers) {
			Squad squad = Armies.addSquad(state, army, unit, ArmyScene.PLACE);
			Village home = scene.capital(Kingdoms.byId(state, army.kingdomId).orElseThrow());
			for (Citizen citizen : home.citizens.stream().filter(Citizen::civilianAdult).limit(soldiers).toList()) {
				Soldier soldier = Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), unit).orElseThrow();
				soldier.position = ArmyScene.PLACE;
				soldier.ammunition = AMMUNITION;
			}
			return squad;
		}

		private Craft craft(int kingdomId, String unit, Vec3d place) {
			Craft craft = new Craft(state.military.newId(), unit, unit, kingdomId, CraftMotion.at(place, 0));
			craft.heavyAmmunition = AMMUNITION;
			craft.lightAmmunition = AMMUNITION;
			state.military.crafts.add(craft);
			return craft;
		}

		private void crewed(Army army, String unit) {
			List<String> seats = RULES.catalog().unit(unit).orElseThrow().crew().seats();
			Squad squad = squad(army, unit, seats.size());
			Craft craft = craft(army.kingdomId, unit, ArmyScene.PLACE);
			for (int i = 0; i < seats.size(); i++) {
				craft.crew.put(seats.get(i), squad.members.get(i).id);
			}
			squad.crafts.add(craft.id);
		}

		private void support(Kingdom kingdom, String unit) {
			craft(kingdom.id, unit, ArmyScene.PLACE.add(new Vec3d(0, 90, 0))).mission =
				new Mission(Mission.Kind.SUPPORT, 1, 1, ArmyScene.PLACE, Manoeuvre.CRUISE, 0, 0);
		}
	}

	private static List<SuggestedPlan> plans(Field field) {
		return SuggestedPlan.of(field.state, RULES.catalog(), RULES.strategies(), Personality.AGGRESSIVE,
			field.state.military.armies.getFirst());
	}

	@Test
	void suggestedPlansUseOnlyKnownEnemies() {
		Field field = new Field(1);
		List<SuggestedPlan> before = plans(field);
		assertFalse(before.isEmpty());
		assertTrue(before.size() <= SuggestedPlan.MOST);
		Army enemy = field.state.military.armies.get(1);
		List<Integer> hidden = Stream.generate(() -> field.squad(enemy, "civilizations:rifleman", Squad.MAX_SOLDIERS))
			.limit(3).map(squad -> squad.id).toList();
		field.battle.sides.set(1, new BattleSide(List.of(enemy.id), hidden));
		assertEquals(before, plans(field));
		field.battle.sides.set(1, new BattleSide(List.of(enemy.id), List.of()));
		assertTrue(plans(field).getFirst().chance() < before.getFirst().chance());
	}

	@Test
	void farEnemyGivesNoSuggestedPlan() {
		Field field = new Field(1);
		field.state.military.battles.clear();
		assertFalse(plans(field).isEmpty());
		field.state.military.armies.get(1).squads.forEach(squad -> squad.members.forEach(soldier ->
			soldier.position = ArmyScene.PLACE.add(new Vec3d(ShoreThreats.SIGHT * 2, 0, 0))));
		assertTrue(plans(field).isEmpty());
	}

	@Test
	void requestsWinAtLeast65PercentOfTheBattles() {
		int wins = 0;
		int losses = 0;
		for (int seed = 0; seed < BATTLES; seed++) {
			int silent = seed % 2;
			Field field = new Field(seed);
			int winner = new CombinedArena(RULES, MOST_STEPS).withoutRequests(silent).run(field.state, field.battle);
			wins += winner == 1 - silent ? 1 : 0;
			losses += winner == silent ? 1 : 0;
		}
		System.out.println("Requests win " + wins + ", lose " + losses + " of " + BATTLES + " battles");
		assertTrue(wins >= WANTED_WINS * BATTLES, "wins " + wins + ", losses " + losses);
	}
}
