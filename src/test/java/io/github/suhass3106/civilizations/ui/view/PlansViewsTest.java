package io.github.suhass3106.civilizations.ui.view;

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
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.tactic.SuggestedPlan;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PlansViewsTest {
	private static final Path STRATEGIES = Path.of("src/main/resources/data/civilizations/civ_strategy");

	private static Map<String, Strategy> strategies() {
		try (Stream<Path> files = Files.list(STRATEGIES)) {
			return files.sorted().map(file ->
					ArmyLifeCodecs.STRATEGY.parse(JsonOps.INSTANCE, TestCatalogs.json(file)).getOrThrow())
				.collect(Collectors.toMap(Strategy::id, Function.identity()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void addSquad(CivWorldState state, Village home, Army army, String unitId, int count,
			Vec3d position) {
		Squad squad = Armies.addSquad(state, army, unitId, position);
		for (Citizen citizen : home.citizens.stream().filter(Citizen::civilianAdult).limit(count).toList()) {
			Soldier soldier = Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), unitId).orElseThrow();
			soldier.position = position;
			soldier.ammunition = 100;
		}
	}

	@Test
	void buildsAtMostThreePlansForEachNonGarrisonArmyAndDiffsOnlyOnChange() {
		MilitaryCatalog catalog = BattleScene.RULES.catalog();
		Map<String, Strategy> strategies = strategies();
		ArmyScene scene = new ArmyScene();
		CivWorldState state = scene.state;
		Kingdom mine = scene.kingdom("Mine", 40);
		Kingdom foe = scene.kingdom("Foe", 40);
		ResearchState research = state.military.research.computeIfAbsent(mine.id, id -> new ResearchState());
		strategies.values().forEach(strategy -> research.finished.add(strategy.topic()));
		Wars.declare(state, mine, foe, "test", 0);

		Army field = Armies.create(state, mine.id, "First Army");
		Army garrison = Armies.create(state, mine.id, "Garrison");
		garrison.garrison = true;
		Army enemy = Armies.create(state, foe.id, "Enemy");

		Village homeA = scene.capital(mine);
		Village homeB = scene.capital(foe);
		addSquad(state, homeA, field, "civilizations:rifleman", 6, ArmyScene.PLACE);
		addSquad(state, homeA, garrison, "civilizations:rifleman", 6, ArmyScene.PLACE);
		addSquad(state, homeB, enemy, "civilizations:rifleman", 6, ArmyScene.PLACE.add(new Vec3d(20, 0, 0)));

		ViewPart.PlansPart first = PlansViews.plans(state, mine, catalog, strategies);
		assertEquals(1, first.armies().size());
		ViewPart.ArmyPlansRow row = first.armies().getFirst();
		assertEquals(field.id, row.armyId());
		assertEquals("First Army", row.armyName());
		assertFalse(row.plans().isEmpty());
		assertTrue(row.plans().size() <= SuggestedPlan.MOST);
		for (ViewPart.PlanRow plan : row.plans()) {
			assertTrue(plan.chancePercent() >= 0 && plan.chancePercent() <= 100);
		}

		ViewPart.PlansPart second = PlansViews.plans(state, mine, catalog, strategies);
		assertEquals(first, second);

		addSquad(state, homeA, field, "civilizations:rifleman", 12, ArmyScene.PLACE);
		ViewPart.PlansPart afterReinforcement = PlansViews.plans(state, mine, catalog, strategies);
		assertFalse(first.equals(afterReinforcement));
		assertEquals(ViewPart.PlansPart.EMPTY, PlansViews.plans(state, null, catalog, strategies));
		assertEquals(List.of(), ViewPart.PlansPart.EMPTY.armies());
	}
}
