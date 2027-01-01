package io.github.suhass3106.civilizations.sim.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutpostStationTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final long PRICE = 160;
	private static final int FAR = 90;

	private final Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
	private final Village outpost = new Village(2, "Outpost", new Pos(1000, 64, 0), 9L);

	@BeforeEach
	void aTownWithAnOutpost() {
		parent.treasury.deposit(1000);
		hallIn(parent);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = parent.id;
		outpost.districtKey = "r:0:0:1";
		outpost.buildRadius = Claims.OUTPOST_BUILD_RADIUS;
	}

	private static void hallIn(Village village) {
		village.buildings.add(new Building(village.newId(), Building.TOWN_HALL, 1, village.centre, 0,
			Set.of(village.centre), 0, 0));
	}

	private static BuildingDefinition definition(String id, Effects effects) {
		return new BuildingDefinition(id, "transport", List.of(new LevelDefinition("t", List.of(new CoinsCost(PRICE)),
			List.of(new BuildingCountRequirement(Building.TOWN_HALL, 1)), effects)), 0);
	}

	private static BuildingDefinition station() {
		return definition(Building.TRAIN_STATION, Effects.station(Stop.GOODS));
	}

	private List<Invalid> problems(BuildingDefinition definition, int distance) {
		Pos place = outpost.centre.offset(distance, 0, 0);
		Pos road = place.offset(1, -1, 0);
		return PlacementValidator.validate(outpost, parent, definition.levels().getFirst(), Set.of(place), place,
			Set.of(road), 0, false, definition.reach(outpost, CONFIG));
	}

	@Test
	void theTownHallOfTheParentIsSufficientForAStationFarFromTheCentre() {
		assertEquals(List.of(), problems(station(), FAR));
		assertEquals(List.of(Invalid.OUTSIDE_RADIUS), problems(station(), CONFIG.outpostStationRadius() + 1));
	}

	@Test
	void aParentWithoutATownHallIsNotSufficient() {
		parent.buildings.clear();
		assertEquals(List.of(Invalid.REQUIREMENTS), problems(station(), FAR));
	}

	@Test
	void aDifferentBuildingNeedsATownHallInTheOutpostAndStaysNear() {
		BuildingDefinition barracks = definition("civilizations:barracks", Effects.NONE);
		assertEquals(List.of(Invalid.REQUIREMENTS), problems(barracks, 10));
		assertEquals(List.of(Invalid.OUTSIDE_RADIUS, Invalid.REQUIREMENTS), problems(barracks, FAR));
	}

	@Test
	void theOutpostKeepsTheRoomOfItsStation() {
		Simulation simulation = new Simulation(CONFIG);
		CivWorldState state = new CivWorldState();
		state.villages.add(parent);
		state.villages.add(outpost);
		outpost.buildingEffects.put(7, Effects.station(Stop.GOODS));
		outpost.buildings.add(new Building(7, Building.TRAIN_STATION, 1, outpost.centre, 0, Set.of(), 0, 0));
		simulation.advance(state, Time.DAY);
		assertEquals(CONFIG.outpostStationRadius(), outpost.buildRadius);
		assertEquals(CONFIG.initialBuildRadius(), parent.buildRadius);

		outpost.kind = VillageKind.SETTLEMENT;
		outpost.stage = StationTowns.Stage.TOWN;
		simulation.advance(state, 2 * Time.DAY);
		assertEquals(CONFIG.outpostStationRadius(), outpost.buildRadius);
	}
}
