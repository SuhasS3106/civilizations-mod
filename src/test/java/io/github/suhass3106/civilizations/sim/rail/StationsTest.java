package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.TestDefinitions;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StationsTest {
	private static final String RAIL_DEPOT = "civilizations:rail_depot";

	private static Effects effects(String definition, int level) {
		return TestDefinitions.level(new Plot(definition, level, "", new Pos(0, 64, 0), 0)).effects();
	}

	private static Village townWith(String definition) {
		Village town = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		town.buildings.add(new Building(4, definition, 1, town.centre, 0, Set.of(), 0, 0));
		town.buildingEffects.put(4, effects(definition, 1));
		return town;
	}

	@Test
	void everythingStopsAtATrainStationOfEachLevel() {
		for (int level = 1; level <= 5; level++) {
			assertEquals(Set.of(Stop.values()), effects(Building.TRAIN_STATION, level).stops(), "level " + level);
		}
	}

	@Test
	void noPassengersStopAtARailDepot() {
		Village base = townWith(RAIL_DEPOT);
		assertEquals(Set.of(Stop.GOODS, Stop.ARMY), Stations.stops(base, 4));
		assertFalse(Stations.has(base, Stop.PASSENGERS));
		assertTrue(Stations.has(base, Stop.ARMY));
	}

	@Test
	void aWarehouseIsNoStation() {
		Village town = townWith(Building.WAREHOUSE);
		assertEquals(List.of(), Stations.in(town));
		assertEquals(1, Stations.in(townWith(Building.TRAIN_STATION)).size());
	}

	@Test
	void aDamagedStationIsStillAStation() {
		assertEquals(Set.of(Stop.values()), effects(Building.TRAIN_STATION, 1).withoutWork().stops());
	}

	@Test
	void theSaveKeepsWhatStops() {
		Effects station = effects(Building.TRAIN_STATION, 1);
		assertEquals(station, DefinitionCodecs.EFFECTS.encodeStart(JsonOps.INSTANCE, station)
			.flatMap(json -> DefinitionCodecs.EFFECTS.parse(JsonOps.INSTANCE, json)).getOrThrow());
	}
}
