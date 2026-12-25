package io.github.suhass3106.civilizations.sim.research;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.military.Production;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class EraChangeTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final String CANNON = "civilizations:cannon";
	private static final Path THEMES = Path.of("src/main/resources/assets/civilizations/themes");

	private final ResearchScene scene = new ResearchScene();
	private final Kingdom arden = scene.learned("Arden");
	private final Village capital = scene.scene.capital(arden);

	private void changeTheEra() {
		scene.finishMedieval(arden);
		scene.keyBuildings(arden);
		assertEquals(Research.Result.STARTED, Research.start(scene.state, ResearchScene.TREE, arden.id, "powder"));
		Research.advance(scene.state, ResearchScene.TREE, 1_000_000);
		assertEquals("gunpowder", arden.era);
	}

	private Building arsenal() {
		Building arsenal = scene.build(arden, "civilizations:arsenal", 1);
		capital.buildingEffects.put(arsenal.id(), Effects.workshop(4, 4));
		return arsenal;
	}

	private Production.Result order(int building) {
		return Production.order(scene.state, CATALOG, ResearchScene.TREE, capital.id, building, CANNON);
	}

	@Test
	void eraStaysWhenAKeyBuildingFalls() {
		changeTheEra();
		capital.buildings.removeIf(building -> building.definitionId().equals("civilizations:gunpowder_factory"));
		Research.advance(scene.state, ResearchScene.TREE, 1000);
		assertEquals("gunpowder", arden.era);
		assertTrue(Research.has(scene.state, arden, "powder"));
	}

	@Test
	void factoryStopsWithoutItsBuilding() {
		changeTheEra();
		scene.research(arden).finished.add("cannon");
		Building arsenal = arsenal();
		assertInstanceOf(Production.Accepted.class, order(arsenal.id()));
		capital.buildings.remove(arsenal);
		capital.buildingEffects.remove(arsenal.id());
		assertInstanceOf(Production.Refused.class, order(arsenal.id()));
		for (int day = 0; day < 30; day++) {
			Production.daily(scene.state, CATALOG);
		}
		assertTrue(scene.state.military.crafts.isEmpty());
	}

	@Test
	void capturedTownGetsTheEraOfItsRuler() {
		changeTheEra();
		Kingdom brenn = scene.learned("Brenn");
		Village town = scene.scene.village(brenn, 10);
		assertFalse(Research.finishedFor(scene.state, town).contains("powder"));
		brenn.villageIds.remove(Integer.valueOf(town.id));
		arden.villageIds.add(town.id);
		assertTrue(Research.finishedFor(scene.state, town).contains("powder"));
	}

	@Test
	void soldUnitCanBeUsedButNotMade() {
		Kingdom brenn = scene.learned("Brenn");
		assertTrue(Recruitment.isLocked(scene.state, ResearchScene.TREE, brenn.id, CANNON));
		Building arsenal = arsenal();
		assertInstanceOf(Production.Refused.class, order(arsenal.id()));
	}

	@Test
	void universityGivesKnowledge() {
		double before = Knowledge.of(scene.state, arden);
		scene.build(arden, "civilizations:university", 2);
		assertEquals(before + 2, Knowledge.of(scene.state, arden));
		assertEquals(5, Knowledge.libraryLevel(scene.state, arden));
	}

	@Test
	void eraHasItsOwnTheme() {
		assertTrue(Files.exists(THEMES.resolve(CATALOG.era("gunpowder").theme() + ".json")));
	}
}
