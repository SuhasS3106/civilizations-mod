package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.siege.PowderLoss;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArsenalStepTest {
	private static final int ARSENAL = 40;
	private static final Effects EFFECTS = new Effects(0, 2, 0, 0, false, 0, 2).with(Works.arsenal(80, 5));

	private static Village village(int staff, long powder, long metal) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		v.stockpile.setCapacity(1000);
		v.stockpile.add(Goods.POWDER, powder);
		v.stockpile.add(Goods.METAL, metal);
		for (int i = 0; i < staff; i++) {
			Citizen citizen = new Citizen(v.newId(), "S", false, false);
			citizen.job = Job.STAFF;
			v.citizens.add(citizen);
		}
		v.buildings.add(new Building(ARSENAL, "civilizations:arsenal", 1, v.centre, 0, Set.of(v.centre), 0, 2));
		v.buildingEffects.put(ARSENAL, EFFECTS);
		Staffing.assign(v);
		return v;
	}

	@Test
	void arsenalMakesCartridgesFromPowder() {
		Village v = village(2, 100, 100);
		ArsenalStep.run(v);
		assertEquals(5, v.stockpile.count(Goods.HEAVY_AMMUNITION));
		assertEquals(80, v.stockpile.count(Goods.LIGHT_AMMUNITION));
		assertEquals(80, v.stockpile.count(Goods.POWDER));
		assertEquals(80, v.stockpile.count(Goods.METAL));
	}

	@Test
	void arsenalWithoutStaffMakesNothing() {
		Village v = village(0, 100, 100);
		ArsenalStep.run(v);
		assertEquals(0, v.stockpile.count(Goods.HEAVY_AMMUNITION));
		assertEquals(0, v.stockpile.count(Goods.LIGHT_AMMUNITION));
		assertEquals(100, v.stockpile.count(Goods.POWDER));
	}

	@Test
	void arsenalKeepsAReserveOfMetal() {
		Village v = village(2, 100, ArsenalStep.METAL_RESERVE + 3);
		ArsenalStep.run(v);
		assertEquals(ArsenalStep.METAL_RESERVE, v.stockpile.count(Goods.METAL));
		assertEquals(1, v.stockpile.count(Goods.HEAVY_AMMUNITION));
		assertEquals(8, v.stockpile.count(Goods.LIGHT_AMMUNITION));
	}

	@Test
	void arsenalStopsWithTenDaysInStore() {
		Village v = village(2, 400, 400);
		v.stockpile.add(Goods.HEAVY_AMMUNITION, 5 * ArsenalStep.DAYS_IN_STORE);
		ArsenalStep.run(v);
		assertEquals(5 * ArsenalStep.DAYS_IN_STORE, v.stockpile.count(Goods.HEAVY_AMMUNITION));
	}

	@Test
	void powderBurnsWithAFarFactory() {
		ArmyScene scene = new ArmyScene();
		Kingdom arden = scene.kingdom("Arden", 4);
		Village town = scene.capital(arden);
		town.stockpile.add(Goods.POWDER, 30);
		town.buildings.add(new Building(ARSENAL, "civilizations:arsenal", 1, town.centre, 0, Set.of(town.centre), 0, 0));
		town.buildingEffects.put(ARSENAL, EFFECTS);
		StructureId id = StructureId.building(town.id, ARSENAL);
		assertEquals(Stage.RUIN, StructureHealth.damage(scene.state, id, 1000));
		StructureDamage damage = scene.state.military.records.siegeDamage.structures.get(id);
		assertTrue(PowderLoss.isBurnedStore(damage));
		StructureHealth.daily(scene.state);
		assertEquals(0, town.stockpile.count(Goods.POWDER));
	}

	@Test
	void cannonTakesShellsFromTheTown() {
		Village v = village(2, 0, 0);
		v.stockpile.add(Goods.HEAVY_AMMUNITION, 7);
		Craft cannon = new Craft(3, "", "civilizations:cannon", 1, CraftMotion.at(ArmyScene.PLACE, 0));
		CraftStones.load(TestCatalogs.real(), cannon, v.stockpile);
		assertEquals(7, cannon.heavyAmmunition);
		assertEquals(0, v.stockpile.count(Goods.HEAVY_AMMUNITION));
	}
}
