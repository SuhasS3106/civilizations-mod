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
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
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
	void aDepotAcceptsWagonsAndRefusesPassengerCoaches() {
		RailScene scene = new RailScene();
		int a = scene.station(0, 0, 2);
		int b = scene.station(500, 0, 2);
		var depot = scene.state.villages.getLast();
		depot.buildings.add(new Building(1, RAIL_DEPOT, 1, depot.centre, 0, Set.of(), 0, 0));
		depot.buildingEffects.put(1, effects(RAIL_DEPOT, 1));
		RailEdge line = scene.line(a, b);
		assertTrue(TrainDispatch.buy(scene.state, a, line.id, List.of(CarKind.LOCOMOTIVE, CarKind.COACH))
			instanceof TrainDispatch.Refused);
		assertTrue(TrainDispatch.buy(scene.state, a, line.id, List.of(CarKind.LOCOMOTIVE, CarKind.WAGON))
			instanceof TrainDispatch.Bought);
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
