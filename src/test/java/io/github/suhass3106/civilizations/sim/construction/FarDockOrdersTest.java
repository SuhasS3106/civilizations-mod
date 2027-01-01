package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders.Ordered;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders.Rejected;
import io.github.suhass3106.civilizations.sim.placement.PathGround.Column;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PathPlanner;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FarDockOrdersTest {
	private static final int Y = 64;
	private static final int SIZE = 5;
	private static final Pos TOWARDS_THE_TOWN = new Pos(-1, 0, 0);
	private static final List<LevelDefinition> LEVELS = List.of(new LevelDefinition("civilizations:dock/level_1",
		List.of(new CoinsCost(30)), List.of(), new Effects(0, 4, 0, 0, false, 0)));
	private static final BuildingDefinition DOCK = new BuildingDefinition("civilizations:dock", "military", LEVELS, 0,
		Optional.of(new BuildingDefinition.Waterside(3, 3, 200)), false);
	private static final BuildingDefinition HOUSE = new BuildingDefinition(Building.HOUSE, "housing", LEVELS, 0);

	private final FlatTerrain terrain = new FlatTerrain(Y);
	private final Village town = town();

	private static Village town() {
		Village town = new Village(1, "Ashford", new Pos(0, Y, 0), 1L);
		town.buildRadius = 48;
		town.treasury.deposit(200);
		return town;
	}

	private static Set<Pos> road() {
		Set<Pos> road = new HashSet<>();
		for (int x = 1; x <= 20; x++) {
			road.add(new Pos(x, Y, 0));
		}
		return road;
	}

	private static PlacedTemplate siteEndingAt(int lastX) {
		Set<Pos> footprint = new HashSet<>();
		Map<Pos, String> blocks = new HashMap<>();
		for (int x = lastX - SIZE + 1; x <= lastX; x++) {
			int halfWidth = x == lastX ? 0 : 2;
			for (int z = -halfWidth; z <= halfWidth; z++) {
				footprint.add(new Pos(x, Y, z));
				blocks.put(new Pos(x, Y, z), "minecraft:stone");
			}
		}
		return new PlacedTemplate(blocks, footprint, new Pos(lastX - SIZE + 1, Y + 1, 0), Optional.empty());
	}

	private PathPlan path(PlacedTemplate site) {
		return PathPlanner.plan(site.entrance(), TOWARDS_THE_TOWN, road(), (x, z) ->
			site.footprint().contains(new Pos(x, Y, z)) ? Column.BLOCKED : Column.land(terrain.surfaceY(x, z)))
			.orElseThrow();
	}

	private ConstructionOrders.Result order(BuildingDefinition definition, PlacedTemplate site, PathPlan path) {
		return ConstructionOrders.build(town, town, definition, 1, site, site.footprint().iterator().next(), 0, road(),
			false, b -> StandingBlocks.NONE, terrain, SimConfig.defaults(), new RailNetwork(), path);
	}

	private Village townWithAFarDock() {
		PlacedTemplate site = siteEndingAt(150);
		assertInstanceOf(Ordered.class, order(DOCK, site, path(site)));
		return town;
	}

	@Test
	void dockAt200BlocksIsAcceptedAnd201Refused() {
		PlacedTemplate near = siteEndingAt(200);
		PlacedTemplate far = siteEndingAt(201);
		assertEquals(List.of(Invalid.OUTSIDE_RADIUS),
			assertInstanceOf(Rejected.class, order(DOCK, far, path(far))).problems());
		assertInstanceOf(Ordered.class, order(DOCK, near, path(near)));
	}

	@Test
	void houseOutsideTheRadiusIsStillRefused() {
		PlacedTemplate site = siteEndingAt(100);
		assertEquals(List.of(Invalid.OUTSIDE_RADIUS),
			assertInstanceOf(Rejected.class, order(HOUSE, site, path(site))).problems());
	}

	@Test
	void dockWithoutAPathIsRefused() {
		assertEquals(List.of(Invalid.NOT_ON_ROAD),
			assertInstanceOf(Rejected.class, order(DOCK, siteEndingAt(100), PathPlan.NONE)).problems());
		assertTrue(town.paths.isEmpty());
	}

	@Test
	void pathIsBuiltBeforeTheDockAndBelongsToTheTown() {
		PlacedTemplate site = siteEndingAt(150);
		PathPlan path = path(site);
		terrain.blocks.put(new Pos(80, Y + 1, 0), FlatTerrain.FLOWER);
		terrain.setSurface(60, 1, Y + 1);
		order(DOCK, site, path);
		List<WorkItem> items = town.constructionQueue.getFirst().items();
		Map<Pos, String> built = new HashMap<>();
		items.stream().filter(item -> path.blocks().contains(item.pos())).forEach(item -> built.put(item.pos(), item.targetBlock()));
		assertEquals(path.blocks(), built.keySet());
		assertEquals(Set.of(PathPlan.DEFAULT_SURFACE), Set.copyOf(built.values()));
		assertTrue(items.stream().anyMatch(item -> item.kind() == WorkKind.CLEAR && item.pos().equals(new Pos(80, Y + 1, 0))));
		assertTrue(items.stream().anyMatch(item -> item.pos().equals(new Pos(60, Y + 1, 1))
			&& item.targetBlock().equals(ConstructionPlanner.AIR)));
		int lastOfThePath = items.stream().map(WorkItem::pos).toList()
			.lastIndexOf(path.line().getFirst());
		int firstOfTheDock = items.stream().map(WorkItem::pos).map(site.footprint()::contains).toList().indexOf(true);
		assertTrue(lastOfThePath < firstOfTheDock);
		assertEquals(path.blocks(), town.paths);
	}

	@Test
	void deckHasPillarsOnlyAtSomePlaces() {
		for (int x = 60; x <= 67; x++) {
			for (int z = -1; z <= 1; z++) {
				terrain.setSurface(x, z, Y - 2);
			}
		}
		PlacedTemplate site = siteEndingAt(150);
		PathPlan path = PathPlanner.plan(site.entrance(), TOWARDS_THE_TOWN, road(), (x, z) ->
			x >= 60 && x <= 67 ? Column.water(Y, 2) : Column.land(Y)).orElseThrow();
		List<WorkItem> items = PathWork.of(path, terrain);
		long decks = items.stream().filter(item -> item.targetBlock().equals(PathPlan.DECK_BLOCK)).count();
		long pillars = items.stream().filter(item -> item.targetBlock().equals("minecraft:oak_log")).count();
		assertEquals(path.deck().size(), decks);
		assertTrue(pillars > 0 && pillars < decks);
	}

	@Test
	void farDockAndItsPathAreInsideTheTown() {
		CivWorldState state = new CivWorldState();
		state.villages.add(townWithAFarDock());
		assertEquals(Optional.of(town), Villages.containing(state, new Pos(148, Y, 0)));
		assertEquals(Optional.of(town), Villages.containing(state, new Pos(165, Y, 10)));
		assertEquals(Optional.of(town), Villages.containing(state, new Pos(90, Y, 3)));
		assertTrue(Villages.containing(state, new Pos(90, Y, 40)).isEmpty());
		assertTrue(Villages.containing(state, new Pos(250, Y, 0)).isEmpty());
	}

	@Test
	void groundIsTooSteepWhenItsHeightDifferenceIsLarge() {
		Set<Pos> site = Set.of(new Pos(0, Y, 0), new Pos(1, Y, 0));
		terrain.setSurface(1, 0, Y + 10);
		assertFalse(PlacementValidator.isTooSteep(site, terrain, 10));
		terrain.setSurface(1, 0, Y + 11);
		assertTrue(PlacementValidator.isTooSteep(site, terrain, 10));
	}

	@Test
	void demolitionOfTheDockLeavesThePath() {
		townWithAFarDock();
		Building dock = town.constructionQueue.removeFirst().target;
		town.buildings.add(dock);
		Set<Pos> path = Set.copyOf(town.paths);
		assertInstanceOf(Ordered.class, ConstructionOrders.demolish(town, dock, StandingBlocks.NONE,
			SimConfig.defaults(), new RailNetwork()));
		assertEquals(path, town.paths);
		assertFalse(town.constructionQueue.getFirst().items().stream().anyMatch(item -> path.contains(item.pos())));
	}
}
