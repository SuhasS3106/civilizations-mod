package io.github.suhass3106.civilizations.sim.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlacementValidatorTest {
	private static final LevelDefinition HOUSE = new LevelDefinition("civilizations:house/level_1",
		List.of(new CoinsCost(20)), List.of(), new Effects(2, 0, 0, 0, false, 0));

	private static Village village() {
		Village v = new Village(1, "Ashford", RoadNetworkTest.CENTRE, 1L);
		v.buildRadius = 48;
		v.treasury.deposit(1000);
		return v;
	}

	private static Set<Pos> footprint(int x0, int z0) {
		Set<Pos> s = new HashSet<>();
		for (int x = x0; x < x0 + 3; x++) {
			for (int z = z0; z < z0 + 3; z++) {
				s.add(new Pos(x, 64, z));
			}
		}
		return s;
	}

	private static Set<Pos> network() {
		return RoadNetwork.connected(RoadNetworkTest.CENTRE, RoadNetworkTest.roadEast(10));
	}

	@Test
	void templateOnNetworkIsValid() {
		Pos entrance = new Pos(5, 65, 1);
		List<PlacementValidator.Invalid> result = PlacementValidator.validate(village(), HOUSE, footprint(4, 1), entrance, network(), 2, false);
		assertEquals(List.of(), result);
	}

	@Test
	void templateNextToIsolatedPatchIsInvalid() {
		Set<Pos> paths = RoadNetworkTest.roadEast(10);
		paths.addAll(Set.of(new Pos(20, 64, 19), new Pos(21, 64, 19), new Pos(22, 64, 19)));
		Set<Pos> network = RoadNetwork.connected(RoadNetworkTest.CENTRE, paths);
		Pos entrance = new Pos(21, 65, 20);
		assertEquals(List.of(PlacementValidator.Invalid.NOT_ON_ROAD),
			PlacementValidator.validate(village(), HOUSE, footprint(20, 20), entrance, network, 2, false));
	}

	@Test
	void outsideRadius() {
		Set<Pos> fp = Set.of(new Pos(49, 64, 0));
		assertTrue(PlacementValidator.validate(village(), HOUSE, fp, new Pos(49, 65, 0), network(), 2, false)
			.contains(PlacementValidator.Invalid.OUTSIDE_RADIUS));
	}

	@Test
	void edgeOfRadiusIsInside() {
		Set<Pos> fp = Set.of(new Pos(48, 64, 0));
		assertTrue(!PlacementValidator.validate(village(), HOUSE, fp, new Pos(48, 65, 0), network(), 2, false)
			.contains(PlacementValidator.Invalid.OUTSIDE_RADIUS));
	}

	@Test
	void overlapNeedsDemolishConfirm() {
		Village v = village();
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(4, 64, 1), 0, footprint(4, 1), 2, 0));
		Pos entrance = new Pos(5, 65, 1);
		assertEquals(List.of(PlacementValidator.Invalid.OVERLAPS_BUILDING),
			PlacementValidator.validate(v, HOUSE, footprint(5, 2), entrance, network(), 2, false));
		assertEquals(List.of(), PlacementValidator.validate(v, HOUSE, footprint(5, 2), entrance, network(), 2, true));
	}

	@Test
	void overlappingAJobIsInvalid() {
		Village v = village();
		Building planned = new Building(v.newId(), Building.HOUSE, 1, new Pos(4, 64, 1), 0, footprint(4, 1), 2, 0);
		v.constructionQueue.add(new ConstructionJob(1, ConstructionJob.Type.BUILD, planned, Effects.NONE, List.of()));
		assertTrue(PlacementValidator.validate(v, HOUSE, footprint(5, 2), new Pos(5, 65, 1), network(), 2, true)
			.contains(PlacementValidator.Invalid.OVERLAPS_JOB));
	}

	@Test
	void bufferReachingTheCentreIsRefused() {
		assertTrue(PlacementValidator.validate(village(), HOUSE, footprint(2, 2), new Pos(3, 65, 2), network(), 3, false)
			.contains(PlacementValidator.Invalid.OVERLAPS_CENTRE));
		assertTrue(!PlacementValidator.validate(village(), HOUSE, footprint(4, 1), new Pos(5, 65, 1), network(), 3, false)
			.contains(PlacementValidator.Invalid.OVERLAPS_CENTRE));
	}

	private static Village neighbour() {
		Village n = new Village(2, "Birchwood", new Pos(100, 64, 100), 2L);
		n.buildRadius = 48;
		return n;
	}

	@Test
	void siteInsideAVillageOfAnotherRulerNamesTheRulerProblem() {
		Village own = village();
		List<PlacementValidator.Invalid> problems = List.of(PlacementValidator.Invalid.OUTSIDE_RADIUS,
			PlacementValidator.Invalid.NOT_ON_ROAD);
		assertEquals(List.of(PlacementValidator.Invalid.NOT_YOUR_VILLAGE, PlacementValidator.Invalid.NOT_ON_ROAD),
			PlacementValidator.explainForeignSite(problems, own, List.of(neighbour()), new Pos(110, 64, 100)));
	}

	@Test
	void siteInOpenLandKeepsTheRadiusProblem() {
		Village own = village();
		List<PlacementValidator.Invalid> problems = List.of(PlacementValidator.Invalid.OUTSIDE_RADIUS);
		assertEquals(problems, PlacementValidator.explainForeignSite(problems, own, List.of(neighbour()),
			new Pos(300, 64, 300)));
	}

	@Test
	void siteThatCrossesTheEdgeOfTheOwnRadiusKeepsTheRadiusProblem() {
		Village own = village();
		Village overlapping = neighbour();
		overlapping.buildRadius = 200;
		List<PlacementValidator.Invalid> problems = List.of(PlacementValidator.Invalid.OUTSIDE_RADIUS);
		assertEquals(problems, PlacementValidator.explainForeignSite(problems, own, List.of(overlapping),
			new Pos(47, 64, 0)));
	}

	private static final BuildingDefinition HOUSE_DEFINITION = new BuildingDefinition(Building.HOUSE, "housing",
		List.of(HOUSE, HOUSE), 2);

	private static Building houseAt(Village v, int x, int z) {
		Building b = new Building(v.newId(), Building.HOUSE, 1, new Pos(x, 64, z), 0, footprint(x, z), 2, 0);
		v.buildings.add(b);
		return b;
	}

	@Test
	void upgradeOnTheRoadIsValid() {
		Village v = village();
		Building b = houseAt(v, 4, 1);
		assertEquals(List.of(), PlacementValidator.validateUpgrade(v, b, HOUSE_DEFINITION, footprint(4, 1),
			new Pos(5, 65, 1), network(), List.of(v)));
	}

	@Test
	void upgradeEntranceOffTheRoadIsRefused() {
		Village v = village();
		Building b = houseAt(v, 4, 1);
		assertEquals(List.of(PlacementValidator.Invalid.NOT_ON_ROAD), PlacementValidator.validateUpgrade(v, b,
			HOUSE_DEFINITION, footprint(4, 1), new Pos(30, 65, 30), network(), List.of(v)));
	}

	@Test
	void upgradeGrowingIntoTheCentreBufferIsRefused() {
		Village v = village();
		Building b = houseAt(v, 4, 1);
		assertTrue(PlacementValidator.validateUpgrade(v, b, HOUSE_DEFINITION, footprint(1, 1), new Pos(5, 65, 1),
			network(), List.of(v)).contains(PlacementValidator.Invalid.OVERLAPS_CENTRE));
	}

	@Test
	void upgradeOverAnotherVillageIsRefused() {
		Village v = village();
		Building b = houseAt(v, 4, 1);
		Village n = neighbour();
		n.buildings.add(new Building(n.newId(), Building.HOUSE, 1, new Pos(7, 64, 1), 0, footprint(7, 1), 2, 0));
		assertEquals(List.of(PlacementValidator.Invalid.OTHER_VILLAGE), PlacementValidator.validateUpgrade(v, b,
			HOUSE_DEFINITION, footprint(5, 1), new Pos(5, 65, 1), network(), List.of(v, n)));
	}

	@Test
	void footprintOverAnotherVillagesBuildingIsRefused() {
		Village n = neighbour();
		n.buildings.add(new Building(n.newId(), Building.HOUSE, 1, new Pos(4, 64, 1), 0, footprint(4, 1), 2, 0));
		assertTrue(PlacementValidator.overlapsOtherVillage(village(), List.of(village(), n), footprint(5, 2), 2));
	}

	@Test
	void footprintOverAnotherVillagesJobIsRefused() {
		Village n = neighbour();
		Building planned = new Building(n.newId(), Building.HOUSE, 1, new Pos(4, 64, 1), 0, footprint(4, 1), 2, 0);
		n.constructionQueue.add(new ConstructionJob(1, ConstructionJob.Type.BUILD, planned, Effects.NONE, List.of()));
		assertTrue(PlacementValidator.overlapsOtherVillage(village(), List.of(village(), n), footprint(5, 2), 2));
	}

	@Test
	void bufferReachingAnotherVillagesCentreIsRefused() {
		Village n = neighbour();
		assertTrue(PlacementValidator.overlapsOtherVillage(village(), List.of(village(), n), footprint(98, 98), 2));
		assertTrue(!PlacementValidator.overlapsOtherVillage(village(), List.of(village(), n), footprint(90, 90), 2));
	}

	@Test
	void ownBuildingsAreNotAnotherVillage() {
		Village own = village();
		own.buildings.add(new Building(own.newId(), Building.HOUSE, 1, new Pos(4, 64, 1), 0, footprint(4, 1), 2, 0));
		assertTrue(!PlacementValidator.overlapsOtherVillage(own, List.of(own), footprint(5, 2), 2));
	}

	@Test
	void unaffordableLevelIsRefused() {
		Village v = new Village(1, "Ashford", RoadNetworkTest.CENTRE, 1L);
		v.buildRadius = 48;
		assertEquals(List.of(PlacementValidator.Invalid.CANNOT_AFFORD),
			PlacementValidator.validate(v, HOUSE, footprint(4, 1), new Pos(5, 65, 1), network(), 2, false));
	}

	@Test
	void levelTwoNeedsTwoHouses() {
		Village v = village();
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(30, 64, 30), 0, Set.of(new Pos(30, 64, 30)), 2, 0));
		LevelDefinition hallLevel2 = new LevelDefinition("civilizations:town_hall/level_2", List.of(new CoinsCost(120)),
			List.of(new BuildingCountRequirement(Building.HOUSE, 2)), new Effects(0, 0, 0, 64, false, 0));
		assertEquals(List.of(PlacementValidator.Invalid.REQUIREMENTS),
			PlacementValidator.validate(v, hallLevel2, footprint(4, 1), new Pos(5, 65, 1), network(), 2, false));
	}

	@Test
	void stationThroatOverlappingBuildingOrOtherThroatIsRefused() {
		Village v = village();
		houseAt(v, 30, 10);
		RailNetwork rail = new RailNetwork();
		RailNode other = new RailNode(rail.newId(), new Vec3d(60, 64, 10), CardinalDir.WEST, 2, 99);
		rail.nodes.add(other);
		rail.reservedByNode.put(other.id(), Set.of(new Pos(50, 0, 10)));
		assertTrue(PlacementValidator.validateThroat(v, List.of(v), rail, Set.of(new Pos(31, 0, 11)))
			.contains(PlacementValidator.Invalid.TRACKS_BLOCKED));
		assertEquals(1, PlacementValidator.throatBlockers(v, List.of(v), Set.of(new Pos(31, 0, 11))).size());
		assertTrue(PlacementValidator.validateThroat(v, List.of(v), rail, Set.of(new Pos(50, 0, 10)))
			.contains(PlacementValidator.Invalid.RAIL_RESERVED));
		assertTrue(PlacementValidator.validateThroat(v, List.of(v), rail, Set.of(new Pos(80, 0, 80))).isEmpty());
	}
}
