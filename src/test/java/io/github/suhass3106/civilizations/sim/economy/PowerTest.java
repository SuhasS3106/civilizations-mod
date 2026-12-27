package io.github.suhass3106.civilizations.sim.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.Works;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PowerTest {
	private static final int RADAR = 9;
	private static final int FACTORY = 4;
	private static final long RADAR_NEEDS = 20;

	private static Village village(int staff) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
		v.stockpile.setCapacity(10_000);
		for (int i = 0; i < staff; i++) {
			Citizen c = new Citizen(v.newId(), "S", false, false);
			c.job = Job.STAFF;
			v.citizens.add(c);
		}
		return v;
	}

	private static Building add(Village v, int id, Effects effects) {
		Building building = new Building(id, "civilizations:test_" + id, 1, new Pos(8, 64, 8), 0, Set.of(), 0, 2);
		v.buildings.add(building);
		v.buildingEffects.put(id, effects);
		Staffing.assign(v);
		return building;
	}

	private static Building radar(Village v) {
		return add(v, RADAR, staffed(1).with(Works.powered(RADAR_NEEDS)));
	}

	private static Effects staffed(int staff) {
		return new Effects(0, staff, 0, 0, false, 0, staff, null, 0, 0);
	}

	private static BuildingDefinition definition(String name) {
		try (Reader reader = new InputStreamReader(PowerTest.class.getResourceAsStream(
				"/data/civilizations/civ_building/" + name + ".json"), StandardCharsets.UTF_8)) {
			return DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Effects effects(String name, int level) {
		return definition(name).level(level).orElseThrow().effects();
	}

	private static void day(Village v) {
		Power.daily(v, EnergySources.WOOD_ONLY);
		RecipeStep.run(v, EnergySources.WOOD_ONLY);
	}

	@Test
	void factoryMakesElectronics() {
		Effects effects = effects("electronics_factory", 1);
		Village v = village(effects.staff());
		add(v, FACTORY, effects);
		v.stockpile.add(Goods.METAL, 100);
		v.energy = 50;
		day(v);
		assertEquals(5, v.stockpile.count(Goods.ELECTRONICS));
		assertEquals(90, v.stockpile.count(Goods.METAL));
		assertEquals(0, v.energy);
		assertTrue(Goods.isKnown(Goods.ELECTRONICS));
	}

	@Test
	void radarWithoutEnergyIsOff() {
		Village v = village(1);
		Building radar = radar(v);
		v.energy = RADAR_NEEDS;
		day(v);
		assertTrue(Power.isOn(v, radar));
		assertEquals(0, v.energy);
		day(v);
		assertFalse(Power.isOn(v, radar));
	}

	@Test
	void powerGoesToDefenceFirst() {
		Effects factory = effects("electronics_factory", 1);
		Village v = village(factory.staff() + 1);
		add(v, FACTORY, factory);
		Building radar = radar(v);
		v.stockpile.add(Goods.METAL, 100);
		v.energy = RADAR_NEEDS + 10;
		day(v);
		assertTrue(Power.isOn(v, radar));
		assertEquals(1, v.stockpile.count(Goods.ELECTRONICS));
	}

	@Test
	void levelThreePowerStationGivesMoreEnergy() {
		assertEquals(3, definition("power_station").levels().size());
		assertTrue(energyOfADay(2) > energyOfADay(1));
		assertTrue(energyOfADay(3) > energyOfADay(2));
	}

	private static long energyOfADay(int level) {
		Effects effects = effects("power_station", level);
		Village v = village(effects.staff());
		add(v, FACTORY, effects);
		v.stockpile.add(Goods.COAL, 1000);
		day(v);
		return v.energy;
	}

	@Test
	void screenTellsWhyABuildingIsOff() {
		Village v = village(1);
		Building radar = radar(v);
		day(v);
		assertEquals(Optional.of(Power.Problem.NO_ENERGY), Power.problem(v, radar));
		v.energy = RADAR_NEEDS;
		day(v);
		assertEquals(Optional.empty(), Power.problem(v, radar));
		v.citizens.clear();
		assertEquals(Optional.of(Power.Problem.NO_STAFF), Power.problem(v, radar));
		assertFalse(Power.isOn(v, radar));
	}

	@Test
	void buildingWithoutStaffUsesNoEnergy() {
		Village v = village(0);
		radar(v);
		v.energy = RADAR_NEEDS;
		day(v);
		assertEquals(RADAR_NEEDS, v.energy);
	}

	@Test
	void buildingThatNeedsNoEnergyHasNoProblem() {
		Village v = village(1);
		Building house = add(v, FACTORY, staffed(1));
		day(v);
		assertEquals(Optional.empty(), Power.problem(v, house));
	}

	@Test
	void powerIsSaved() {
		Village v = village(1);
		Building radar = radar(v);
		v.energy = RADAR_NEEDS;
		day(v);
		Village loaded = StateCodecs.VILLAGE.parse(JsonOps.INSTANCE,
			StateCodecs.VILLAGE.encodeStart(JsonOps.INSTANCE, v).getOrThrow()).getOrThrow();
		assertTrue(v.sameContent(loaded));
		assertTrue(v.sameContent(v.copy()));
		assertTrue(v.copy().poweredBuildings.contains(radar.id()));
		assertTrue(loaded.poweredBuildings.contains(radar.id()));
	}
}
