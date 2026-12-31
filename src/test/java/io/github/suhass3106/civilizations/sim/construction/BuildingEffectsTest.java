package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BuildingEffectsTest {
	private static final int FIELD = 500;
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final Effects OLD = new Effects(0, 2, 12, 0, false, 0);
	private static final Effects NEW = new Effects(1, 3, 20, 0, false, 0);
	private static final Effects NEW_SECOND = new Effects(4, 6, 40, 0, false, 0);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Village town = scene.capital(scene.kingdom("Arden", 5));
	private final StructureId field = StructureId.building(town.id, FIELD);

	private static Function<String, Optional<BuildingDefinition>> data(Effects... levels) {
		BuildingDefinition definition = new BuildingDefinition(Building.WHEAT_FIELD, "food",
			List.of(levels).stream().map(effects -> new LevelDefinition("t", List.of(), List.of(), effects)).toList(), 1);
		return id -> Optional.of(definition).filter(found -> found.id().equals(id));
	}

	@BeforeEach
	void anOldField() {
		build(1, OLD);
	}

	private void build(int level, Effects effects) {
		town.buildings.clear();
		town.buildings.add(new Building(FIELD, Building.WHEAT_FIELD, level, new Pos(0, 64, 0), 0,
			Set.of(new Pos(0, 64, 0), new Pos(1, 64, 0)), effects.beds(), effects.jobSlots()));
		town.buildingEffects.put(FIELD, effects);
	}

	private Effects effects() {
		return town.buildingEffects.get(FIELD);
	}

	@Test
	void aFinishedBuildingGetsTheNewNumbers() {
		assertTrue(BuildingEffects.refresh(state, data(NEW), CONFIG));
		assertEquals(NEW, effects());
		assertEquals(1, town.buildings.getFirst().beds());
		assertEquals(3, town.buildings.getFirst().jobSlots());
	}

	@Test
	void theLevelOfTheBuildingSelectsTheNumbers() {
		build(2, OLD);
		assertTrue(BuildingEffects.refresh(state, data(NEW, NEW_SECOND), CONFIG));
		assertEquals(NEW_SECOND, effects());
	}

	@Test
	void aMissingDefinitionKeepsTheOldEffects() {
		assertFalse(BuildingEffects.refresh(state, id -> Optional.empty(), CONFIG));
		assertEquals(OLD, effects());
	}

	@Test
	void aLevelThatIsNotInTheDataKeepsTheOldEffects() {
		build(3, OLD);
		assertFalse(BuildingEffects.refresh(state, data(NEW), CONFIG));
		assertEquals(OLD, effects());
	}

	@Test
	void aDamagedBuildingStaysStopped() {
		StructureHealth.damage(state, field, 1_000);
		assertTrue(BuildingEffects.refresh(state, data(NEW), CONFIG));
		assertEquals(0, effects().foodPerDay());
		StructureHealth.daily(state);
		StructureHealth.finish(state, state.military.records.siegeDamage.structures.get(field));
		assertEquals(20, effects().foodPerDay());
	}

	@Test
	void anUpgradeOfADamagedBuildingKeepsWorking() {
		StructureHealth.damage(state, field, 1_000);
		town.buildings.set(0, town.buildings.getFirst().withPlaces(NEW.beds(), NEW.jobSlots()));
		town.buildingEffects.put(FIELD, NEW);
		BuildingEffects.refresh(state, data(NEW), CONFIG);
		assertEquals(NEW, effects());
		assertFalse(state.military.records.siegeDamage.structures.containsKey(field));
	}

	@Test
	void aChangeOfTheFoodKeepsTheFirstStoreOfAFlagSettlement() {
		town.stockpile.setCapacity(Flags.FIRST_CAPACITY);
		assertTrue(BuildingEffects.refresh(state, data(NEW), CONFIG));
		assertEquals(Flags.FIRST_CAPACITY, town.stockpile.capacity());
	}

	@Test
	void aLargerStoreIsAddedToTheCapacity() {
		town.stockpile.setCapacity(Flags.FIRST_CAPACITY);
		assertTrue(BuildingEffects.refresh(state, data(new Effects(0, 2, 12, 0, false, 100)), CONFIG));
		assertEquals(Flags.FIRST_CAPACITY + 100, town.stockpile.capacity());
	}

	@Test
	void aSmallerWarehouseLosesNoGoods() {
		build(1, new Effects(0, 0, 0, 0, false, 100_000));
		Simulation.applyEffects(town, CONFIG);
		town.stockpile.add(Goods.WOOD, town.stockpile.capacity());
		long wood = town.stockpile.count(Goods.WOOD);
		assertTrue(BuildingEffects.refresh(state, data(new Effects(0, 0, 0, 0, false, 100)), CONFIG));
		assertEquals(wood, town.stockpile.count(Goods.WOOD));
	}

	@Test
	void theSecondRefreshChangesNothing() {
		StructureHealth.damage(state, field, 1_000);
		BuildingEffects.refresh(state, data(NEW), CONFIG);
		CivWorldState before = state.copy();
		assertFalse(BuildingEffects.refresh(state, data(NEW), CONFIG));
		assertEquals(before, state);
	}
}
