package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders.Ordered;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders.Rejected;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConstructionOrdersTest {
	private static final int Y = 64;
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final Effects HOUSE_EFFECTS = new Effects(3, 0, 0, 0, false, 0);

	private static final BuildingDefinition HOUSE = new BuildingDefinition(Building.HOUSE, "housing",
		List.of(new LevelDefinition("civilizations:house/level_1", List.of(new CoinsCost(30)), List.of(), HOUSE_EFFECTS)), 2);

	private static final BuildingDefinition TOWN_HALL = new BuildingDefinition(Building.TOWN_HALL, "civic",
		List.of(
			new LevelDefinition("civilizations:town_hall/level_1", List.of(new CoinsCost(60)), List.of(),
				new Effects(0, 0, 0, 48, true, 0)),
			new LevelDefinition("civilizations:town_hall/level_2", List.of(new CoinsCost(100)), List.of(),
				new Effects(0, 0, 0, 64, true, 0))),
		2);

	private final FlatTerrain terrain = new FlatTerrain(Y);

	private static Village village() {
		Village v = new Village(1, "Ashford", new Pos(0, Y, 0), 1L);
		v.buildRadius = 48;
		v.treasury.deposit(200);
		return v;
	}

	private static Set<Pos> road() {
		Set<Pos> road = new HashSet<>();
		for (int x = 1; x <= 20; x++) {
			road.add(new Pos(x, Y, 0));
		}
		return road;
	}

	private static Set<Pos> square(int x0, int z0, int size) {
		Set<Pos> s = new HashSet<>();
		for (int x = x0; x < x0 + size; x++) {
			for (int z = z0; z < z0 + size; z++) {
				s.add(new Pos(x, Y, z));
			}
		}
		return s;
	}

	private static PlacedTemplate site(int x0, int z0, int size) {
		Set<Pos> footprint = square(x0, z0, size);
		Map<Pos, String> blocks = new HashMap<>();
		footprint.forEach(p -> blocks.put(p, "minecraft:stone"));
		blocks.put(new Pos(x0, Y + 1, z0), "minecraft:torch");
		return new PlacedTemplate(blocks, footprint, new Pos(x0 + 1, Y + 1, z0), Optional.empty());
	}

	private static Building oldHouse(Village v, Set<Pos> footprint) {
		Building b = new Building(v.newId(), Building.HOUSE, 1, new Pos(5, Y, 2), 0, footprint, 2, 0);
		v.buildings.add(b);
		return b;
	}

	@Test
	void buildPaysPlansAndQueues() {
		Village v = village();
		terrain.blocks.put(new Pos(3, Y + 1, 2), FlatTerrain.FLOWER);
		ConstructionOrders.Result result = ConstructionOrders.build(v, HOUSE, 1, site(4, 1, 3), new Pos(4, Y, 1), 0, road(),
			false, b -> StandingBlocks.NONE, terrain, CONFIG);
		Ordered ordered = assertInstanceOf(Ordered.class, result);
		assertEquals(1, ordered.jobIds().size());
		assertEquals(170, v.treasury.balance());
		assertEquals(1, v.constructionQueue.size());
		ConstructionJob job = v.constructionQueue.get(0);
		assertEquals(ConstructionJob.Type.BUILD, job.type);
		assertEquals(WorkKind.CLEAR, job.items().get(0).kind());
		assertEquals(WorkKind.PLACE, job.items().get(job.items().size() - 1).kind());
		assertEquals(HOUSE_EFFECTS, job.effects);
		assertEquals(3, job.target.beds());
		assertEquals(HOUSE.levels().getFirst().template(), job.target.model());
	}

	@Test
	void rejectedOrderChangesNothing() {
		Village v = village();
		Village before = v.copy();
		ConstructionOrders.Result result = ConstructionOrders.build(v, HOUSE, 1, site(4, 20, 3), new Pos(4, Y, 20), 0, road(),
			false, b -> StandingBlocks.NONE, terrain, CONFIG);
		assertEquals(List.of(Invalid.NOT_ON_ROAD), assertInstanceOf(Rejected.class, result).problems());
		assertTrue(before.sameContent(v));
	}

	private static BuildingDefinition woodHall() {
		return new BuildingDefinition(Building.TOWN_HALL, "civic", List.of(
			new LevelDefinition("civilizations:town_hall/level_1", List.of(new CoinsCost(30), new GoodsCost(Goods.WOOD, 60)),
				List.of(), new Effects(0, 0, 0, 48, true, 0))), 2);
	}

	@Test
	void oneMissingGoodTakesNothing() {
		Village v = village();
		v.stockpile.add(Goods.WOOD, 10);
		ConstructionOrders.Result result = ConstructionOrders.build(v, woodHall(), 1, site(4, 1, 3), new Pos(4, Y, 1), 0,
			road(), false, b -> StandingBlocks.NONE, terrain, CONFIG);
		assertEquals(List.of(Invalid.CANNOT_AFFORD), assertInstanceOf(Rejected.class, result).problems());
		assertEquals(200, v.treasury.balance());
		assertEquals(10, v.stockpile.count(Goods.WOOD));
		assertEquals(0, v.constructionQueue.size());
	}

	@Test
	void goodsCostIsPaidFromTheStockpileWhenOrdered() {
		Village v = village();
		v.stockpile.add(Goods.WOOD, 80);
		ConstructionOrders.Result result = ConstructionOrders.build(v, woodHall(), 1, site(4, 1, 3), new Pos(4, Y, 1), 0,
			road(), false, b -> StandingBlocks.NONE, terrain, CONFIG);
		assertInstanceOf(Ordered.class, result);
		assertEquals(170, v.treasury.balance());
		assertEquals(20, v.stockpile.count(Goods.WOOD));
	}

	@Test
	void confirmedDemolitionQueuesFirst() {
		Village v = village();
		Building old = oldHouse(v, square(5, 2, 3));
		Map<Pos, String> oldBlocks = Map.of(new Pos(5, Y + 1, 2), "minecraft:stone", new Pos(6, Y + 1, 2), "minecraft:stone");
		ConstructionOrders.Result result = ConstructionOrders.build(v, HOUSE, 1, site(4, 1, 3), new Pos(4, Y, 1), 0, road(),
			true, b -> StandingBlocks.onLand(oldBlocks, Y), terrain, CONFIG);
		Ordered ordered = assertInstanceOf(Ordered.class, result);
		assertEquals(2, ordered.jobIds().size());
		assertEquals(ConstructionJob.Type.DEMOLISH, v.constructionQueue.get(0).type);
		assertEquals(old, v.constructionQueue.get(0).target);
		assertEquals(ConstructionJob.Type.BUILD, v.constructionQueue.get(1).type);
		assertEquals(200 - 10 - 30, v.treasury.balance());
		assertEquals(45, v.approval.value());
	}

	@Test
	void demolitionCostCountsInAffordability() {
		Village v = village();
		v.treasury.withdraw(165);
		oldHouse(v, square(5, 2, 3));
		ConstructionOrders.Result result = ConstructionOrders.build(v, HOUSE, 1, site(4, 1, 3), new Pos(4, Y, 1), 0, road(),
			true, b -> StandingBlocks.NONE, terrain, CONFIG);
		assertEquals(List.of(Invalid.CANNOT_AFFORD), assertInstanceOf(Rejected.class, result).problems());
		assertEquals(35, v.treasury.balance());
	}

	@Test
	void footprintOnTheBellIsRefused() {
		Village v = village();
		BuildingDefinition wide = new BuildingDefinition(Building.HOUSE, "housing", HOUSE.levels(), 3);
		ConstructionOrders.Result result = ConstructionOrders.build(v, wide, 1, site(2, 1, 3), new Pos(2, Y, 1), 0, road(),
			false, b -> StandingBlocks.NONE, terrain, CONFIG);
		assertTrue(assertInstanceOf(Rejected.class, result).problems().contains(Invalid.OVERLAPS_CENTRE));
	}

	private static Building hall(Village v, int level, PlacedTemplate placed) {
		Building b = new Building(v.newId(), Building.TOWN_HALL, level, new Pos(4, Y, 1), 0, placed.footprint(), 0, 0);
		v.buildings.add(b);
		return b;
	}

	@Test
	void upgradeKeepsOriginAndPlansOnlyTheDifference() {
		Village v = village();
		PlacedTemplate level1 = site(4, 1, 3);
		PlacedTemplate level2 = site(4, 1, 5);
		Building hall = hall(v, 1, level1);
		Pos sameBlock = new Pos(4, Y, 1);
		ConstructionOrders.Result result = ConstructionOrders.upgrade(v, hall, TOWN_HALL, level1, level2, terrain, road(),
			List.of(v), CONFIG, new RailNetwork());
		assertInstanceOf(Ordered.class, result);
		ConstructionJob job = v.constructionQueue.get(0);
		assertEquals(ConstructionJob.Type.UPGRADE, job.type);
		assertEquals(2, job.target.level());
		assertEquals(TOWN_HALL.levels().getLast().template(), job.target.model());
		assertEquals(hall.id(), job.target.id());
		assertEquals(hall.origin(), job.target.origin());
		assertEquals(100, v.treasury.balance());
		assertTrue(job.items().stream().noneMatch(i -> i.kind() == WorkKind.PLACE && i.pos().equals(sameBlock)));
		assertTrue(job.items().stream().anyMatch(i -> i.kind() == WorkKind.PLACE && i.pos().equals(new Pos(8, Y, 5))));
	}

	@Test
	void maxLevelIsNotUpgradable() {
		Village v = village();
		PlacedTemplate placed = site(4, 1, 3);
		Building top = new Building(v.newId(), Building.TOWN_HALL, 2, new Pos(20, Y, 20), 0, Set.of(), 0, 0);
		assertEquals(List.of(Invalid.NOT_UPGRADABLE),
			assertInstanceOf(Rejected.class, ConstructionOrders.upgrade(
				v, top, TOWN_HALL, placed, placed, terrain, road(), List.of(v), CONFIG, new RailNetwork())).problems());
	}

	@Test
	void upgradeWhileBusyIsRefused() {
		Village v = village();
		PlacedTemplate level1 = site(4, 1, 3);
		PlacedTemplate level2 = site(4, 1, 5);
		Building hall = hall(v, 1, level1);
		assertInstanceOf(Ordered.class, ConstructionOrders.upgrade(v, hall, TOWN_HALL, level1, level2, terrain, road(),
			List.of(v), CONFIG, new RailNetwork()));
		v.treasury.deposit(500);
		assertTrue(assertInstanceOf(Rejected.class, ConstructionOrders.upgrade(
			v, hall, TOWN_HALL, level1, level2, terrain, road(), List.of(v), CONFIG, new RailNetwork())).problems().contains(Invalid.BUSY));
	}

	@Test
	void demolitionMakesResidentsHomeless() {
		Village v = village();
		Building house = oldHouse(v, square(5, 2, 3));
		Citizen resident = new Citizen(v.newId(), "Resident", false, false);
		resident.homeBuildingId = house.id();
		v.citizens.add(resident);
		Ordered ordered = assertInstanceOf(Ordered.class,
			ConstructionOrders.demolish(v, house,
				StandingBlocks.onLand(Map.of(new Pos(5, Y + 1, 2), "minecraft:stone"), Y), CONFIG, new RailNetwork()));
		assertEquals(190, v.treasury.balance());
		new Simulation(CONFIG).finishJob(v, ordered.jobIds().get(0));
		assertNull(resident.homeBuildingId);
		assertTrue(v.buildings.isEmpty());
	}

	@Test
	void demolishNeedsCoinsAndAnIdleBuilding() {
		Village v = village();
		Building house = oldHouse(v, square(5, 2, 3));
		assertInstanceOf(Ordered.class, ConstructionOrders.demolish(v, house, StandingBlocks.NONE, CONFIG, new RailNetwork()));
		assertTrue(assertInstanceOf(Rejected.class, ConstructionOrders.demolish(v, house, StandingBlocks.NONE, CONFIG, new RailNetwork()))
			.problems().contains(Invalid.BUSY));
		Village poor = village();
		poor.treasury.withdraw(195);
		Building other = oldHouse(poor, square(5, 2, 3));
		assertEquals(List.of(Invalid.CANNOT_AFFORD),
			assertInstanceOf(Rejected.class,
				ConstructionOrders.demolish(poor, other, StandingBlocks.NONE, CONFIG, new RailNetwork())).problems());
	}

	@Test
	void upgradeAndDemolishRefuseBusyStation() {
		Village v = village();
		PlacedTemplate level1 = site(4, 1, 3);
		PlacedTemplate level2 = site(4, 1, 5);
		Building station = hall(v, 1, level1);
		RailNetwork rail = new RailNetwork();
		RailEdge throat = new RailEdge(rail.newId(), EdgeKind.THROAT, 1, 1,
			List.of(CubicBezier3D.line(new Vec3d(0, Y, 0), new Vec3d(10, Y, 0))));
		throat.status = EdgeStatus.ACTIVE;
		throat.stationVillageId = v.id;
		throat.stationBuildingId = station.id();
		rail.edges.add(throat);
		TrainState train = new TrainState(rail.newId(), v.id, Service.NONE, 1, List.of(CarKind.LOCOMOTIVE));
		train.platformEdgeId = throat.id;
		rail.trains.add(train);
		assertEquals(List.of(Invalid.STATION_BUSY),
			assertInstanceOf(Rejected.class, ConstructionOrders.upgrade(
				v, station, TOWN_HALL, level1, level2, terrain, road(), List.of(v), CONFIG, rail)).problems());
		assertEquals(List.of(Invalid.STATION_BUSY),
			assertInstanceOf(Rejected.class,
				ConstructionOrders.demolish(v, station, StandingBlocks.NONE, CONFIG, rail)).problems());
		assertEquals(List.of(Invalid.STATION_BUSY),
			assertInstanceOf(Rejected.class,
				ConstructionOrders.build(v, HOUSE, 1, site(4, 1, 3), new Pos(4, Y, 1), 0, road(),
					true, b -> StandingBlocks.NONE, terrain, CONFIG, rail)).problems());
	}
}
