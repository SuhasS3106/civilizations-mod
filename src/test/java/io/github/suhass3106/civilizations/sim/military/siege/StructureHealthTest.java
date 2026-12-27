package io.github.suhass3106.civilizations.sim.military.siege;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StructureHealthTest {
	private static final int FARM = 500;
	private static final Effects FARMING = new Effects(0, 2, 12, 0, false, 0);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 20);
	private final Village town = scene.capital(arden);
	private final StructureId farm = StructureId.building(town.id, FARM);
	private final double full = 25 * StructureHealth.BUILDING_HEALTH_FOR_A_COLUMN;

	@BeforeEach
	void aFarm() {
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < 5; z++) {
				footprint.add(new Pos(x, 64, z));
			}
		}
		town.buildings.add(new Building(FARM, Building.WHEAT_FIELD, 1, new Pos(0, 64, 0), 0, footprint, 0, 2));
		town.buildingEffects.put(FARM, FARMING);
	}

	@Test
	void starFortWallResistsACannonThreeTimesLonger() {
		int columns = 8 * 5;
		double medieval = 8 * 3 * StructureHealth.WALL_HEALTH_FOR_A_COLUMN;
		Set<Pos> footprint = new HashSet<>();
		for (int i = 0; i < columns; i++) {
			footprint.add(new Pos(i, 64, 40));
		}
		town.buildings.add(new Building(FARM + 1, "civilizations:star_fort", 1, new Pos(0, 64, 40), 0, footprint, 0, 0));
		town.buildingEffects.put(FARM + 1, Effects.NONE.with(Works.wall(36)));
		StructureHealth.damage(state, StructureId.building(town.id, FARM + 1), 1);
		assertEquals(3 * medieval,
			state.military.records.siegeDamage.structures.get(StructureId.building(town.id, FARM + 1)).full());
	}

	@Test
	void damageGoesThroughFourStages() {
		assertEquals(Stage.WHOLE, StructureHealth.damage(state, farm, full * 0.2));
		assertEquals(Stage.DAMAGED, StructureHealth.damage(state, farm, full * 0.1));
		assertEquals(Stage.BROKEN, StructureHealth.damage(state, farm, full * 0.4));
		assertEquals(Stage.RUIN, StructureHealth.damage(state, farm, full));
	}

	@Test
	void damagedBuildingStopsItsWork() {
		StructureHealth.damage(state, farm, full * 0.2);
		assertEquals(FARMING, town.buildingEffects.get(FARM), "a small damage does not stop the work");
		StructureHealth.damage(state, farm, full * 0.2);
		assertEquals(0, town.buildingEffects.get(FARM).foodPerDay());
	}

	@Test
	void citizensRepairAStageThatTheTownPaid() {
		StructureHealth.damage(state, farm, full * 0.3);
		StructureHealth.show(state, state.military.records.siegeDamage.structures.get(farm), Stage.DAMAGED);
		assertEquals(Repairs.Result.STARTED, Repairs.start(state, town, farm, List.of()));
		StructureHealth.daily(state);
		assertEquals(Stage.WHOLE, StructureHealth.stage(state, farm));
		assertEquals(FARMING, town.buildingEffects.get(FARM));
		for (int day = 0; day < 10; day++) {
			StructureHealth.daily(state);
		}
		assertTrue(state.military.records.siegeDamage.structures.containsKey(farm), "the blocks are not repaired yet");
		StructureHealth.show(state, state.military.records.siegeDamage.structures.get(farm), Stage.WHOLE);
		assertTrue(state.military.records.siegeDamage.structures.isEmpty());
	}

	@Test
	void nobodyRepairsInASiege() {
		StructureHealth.damage(state, farm, full * 0.3);
		Repairs.start(state, town, farm, List.of());
		state.military.records.sieges.put(town.id, new Siege(town.id, 99, 1, 5));
		StructureHealth.daily(state);
		assertEquals(Stage.DAMAGED, StructureHealth.stage(state, farm));
	}

	@Test
	void aNewBuildingForgetsTheOldDamage() {
		StructureHealth.damage(state, farm, full);
		Effects better = new Effects(0, 3, 20, 0, false, 0);
		town.buildingEffects.put(FARM, better);
		StructureHealth.daily(state);
		assertEquals(Stage.WHOLE, StructureHealth.stage(state, farm));
		assertEquals(better, town.buildingEffects.get(FARM));
	}

	@Test
	void townHallKeepsItsLandAndItsStore() {
		Effects hall = new Effects(4, 2, 0, 80, true, 300, 3);
		town.buildingEffects.put(FARM, hall);
		StructureHealth.damage(state, farm, full);
		Effects now = town.buildingEffects.get(FARM);
		assertEquals(80, now.buildRadius());
		assertEquals(300, now.storage());
		assertTrue(now.seatOfGovernment());
		assertEquals(0, now.staff());
	}

	@Test
	void aWallHasItsOwnHealth() {
		StructureId wall = StructureId.wall(town.id, 2);
		assertEquals(Stage.WHOLE, StructureHealth.damageWall(state, wall, 20, 50));
		assertEquals(Stage.RUIN, StructureHealth.damageWall(state, wall, 20, 400));
	}

	@Test
	void unknownBuildingTakesNoDamage() {
		assertEquals(Stage.WHOLE, StructureHealth.damage(state, StructureId.building(town.id, 9999), 100));
		assertTrue(state.military.records.siegeDamage.structures.isEmpty());
	}

	@Test
	void highThinBlocksFallFirst() {
		Map<Pos, String> blocks = new HashMap<>();
		for (int x = 0; x < 3; x++) {
			for (int y = 0; y < 3; y++) {
				blocks.put(new Pos(x, y, 0), "stone");
			}
		}
		Pos chimney = new Pos(0, 3, 0);
		blocks.put(chimney, "stone");
		assertEquals(Set.of(), RuinBlocks.missing(blocks, block -> true, Stage.WHOLE));
		assertEquals(Set.of(chimney), RuinBlocks.missing(blocks, block -> true, Stage.DAMAGED));
		Set<Pos> ruin = RuinBlocks.missing(blocks, block -> true, Stage.RUIN);
		assertEquals(7, ruin.size());
		assertFalse(ruin.contains(new Pos(1, 0, 0)));
	}

	@Test
	void blocksThatMayNotFallStay() {
		Map<Pos, String> blocks = Map.of(new Pos(0, 5, 0), "chest", new Pos(0, 0, 0), "stone", new Pos(1, 0, 0), "stone");
		assertFalse(RuinBlocks.missing(blocks, block -> !block.equals("chest"), Stage.RUIN).contains(new Pos(0, 5, 0)));
	}
}
