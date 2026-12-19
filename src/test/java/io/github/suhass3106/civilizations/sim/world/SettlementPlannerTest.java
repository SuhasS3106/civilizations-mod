package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.WorldPort;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Exit;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.PlantKind;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.WallPart;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

class SettlementPlannerTest {
	private static final int SEEDS = 50;
	private static final int X = 1000;
	private static final int Z = -2000;
	private static final int Y = 70;
	private static final String GATE = "civilizations:gate/level_1";
	private static final TestShapes SHAPES = new TestShapes();

	private static SettlementSite site(boolean capital, long seed) {
		return new SettlementSite(new SiteKey(0, -2, capital ? 0 : 1), capital, X, Z, Y, "minecraft:plains", seed);
	}

	private static void forEachPlan(TestShapes shapes, BiConsumer<SettlementPlan, String> check) {
		for (long seed = 0; seed < SEEDS; seed++) {
			for (boolean capital : new boolean[] {false, true}) {
				SettlementPlan plan = SettlementPlanner.plan(site(capital, seed), shapes);
				check.accept(plan, (capital ? "capital " : "village ") + seed);
			}
		}
	}

	private static Set<Pos> columns(String templateId, Pos origin, int rotation) {
		return columns(SHAPES, templateId, origin, rotation);
	}

	private static Set<Pos> columns(TestShapes shapes, String templateId, Pos origin, int rotation) {
		Set<Pos> columns = new HashSet<>();
		shapes.get(templateId, rotation).footprint()
			.forEach(p -> columns.add(new Pos(p.x() + origin.x(), 0, p.z() + origin.z())));
		return columns;
	}

	private static Set<Pos> columns(Plot plot) {
		return columns(plot.templateId(), plot.origin(), plot.rotation());
	}

	private static Set<Pos> grown(Set<Pos> columns, int by) {
		Set<Pos> grown = new HashSet<>();
		for (Pos p : columns) {
			for (int dx = -by; dx <= by; dx++) {
				for (int dz = -by; dz <= by; dz++) {
					grown.add(p.offset(dx, 0, dz));
				}
			}
		}
		return grown;
	}

	private static void addStreet(Set<Pos> columns, Street street, int y) {
		for (int x = street.minX(); x <= street.maxX(); x++) {
			for (int z = street.minZ(); z <= street.maxZ(); z++) {
				columns.add(new Pos(x, y, z));
			}
		}
	}

	private static Set<Pos> streetColumns(SettlementPlan plan, int y) {
		Set<Pos> columns = new HashSet<>();
		addStreet(columns, plan.square(), y);
		plan.streets().forEach(street -> addStreet(columns, street, y));
		return columns;
	}

	private static Set<Pos> wallColumns(SettlementPlan plan, boolean gates) {
		Set<Pos> columns = new HashSet<>();
		for (WallPart part : plan.wall()) {
			if (gates || !part.templateId().equals(GATE)) {
				columns.addAll(columns(part.templateId(), part.origin(), part.rotation()));
			}
		}
		return columns;
	}

	private static boolean overlap(Set<Pos> a, Set<Pos> b) {
		return a.stream().anyMatch(b::contains);
	}

	private static List<Plot> plots(SettlementPlan plan, String definitionId) {
		return plan.plots().stream().filter(p -> p.definitionId().equals(definitionId)).toList();
	}

	private static void assertNoOverlap(TestShapes shapes, SettlementPlan plan, String name) {
		Set<Pos> streets = streetColumns(plan, 0);
		Set<Pos> wall = wallColumns(plan, true);
		List<Set<Pos>> footprints = new ArrayList<>();
		for (Plot plot : plan.plots()) {
			Set<Pos> columns = columns(shapes, plot.templateId(), plot.origin(), plot.rotation());
			assertFalse(overlap(columns, streets), name + " street under " + plot);
			assertFalse(overlap(columns, wall), name + " wall in " + plot);
			footprints.add(columns);
		}
		for (int i = 0; i < footprints.size(); i++) {
			Set<Pos> buffered = grown(footprints.get(i), shapes.buffer(plan.plots().get(i).definitionId()));
			for (int j = 0; j < footprints.size(); j++) {
				assertFalse(i != j && overlap(buffered, footprints.get(j)),
					name + " " + plan.plots().get(i) + " " + plan.plots().get(j));
			}
		}
		assertFalse(overlap(wallColumns(plan, false), streets), name + " wall on a street");
	}

	@Test
	void everythingIsInsideTheArea() {
		forEachPlan(SHAPES, (plan, name) -> {
			int half = plan.site().capital() ? SettlementPlanner.HALF_CAPITAL : SettlementPlanner.HALF_VILLAGE;
			Set<Pos> all = streetColumns(plan, 0);
			plan.plots().forEach(plot -> all.addAll(columns(plot)));
			plan.plants().forEach(plant -> all.add(plant.pos()));
			all.addAll(wallColumns(plan, true));
			for (Pos p : all) {
				assertTrue(Math.abs(p.x() - X) <= half && Math.abs(p.z() - Z) <= half, name + " " + p);
			}
		});
	}

	@Test
	void groundPartsAreAtTheSurface() {
		forEachPlan(SHAPES, (plan, name) -> {
			assertEquals(new Pos(X, Y + 1, Z), plan.bell());
			assertTrue(plan.plots().stream().allMatch(p -> p.origin().y() == Y), name);
			assertTrue(plan.wall().stream().allMatch(p -> p.origin().y() == Y), name);
			assertTrue(plan.plants().stream().allMatch(p -> p.pos().y() == Y + 1), name);
		});
	}

	@Test
	void nothingOverlaps() {
		forEachPlan(SHAPES, (plan, name) -> assertNoOverlap(SHAPES, plan, name));
	}

	@Test
	void everyEntranceTouchesAStreet() {
		forEachPlan(SHAPES, (plan, name) -> {
			Set<Pos> network = RoadNetwork.connected(plan.bell(), streetColumns(plan, Y));
			for (Plot plot : plan.plots()) {
				Pos entrance = SHAPES.get(plot.templateId(), plot.rotation()).at(plot.origin()).entrance();
				assertTrue(RoadNetwork.touches(entrance, network), name + " " + plot);
			}
		});
	}

	@Test
	void townHallEntranceIsOnTheSquare() {
		forEachPlan(SHAPES, (plan, name) -> {
			Plot hall = plots(plan, Building.TOWN_HALL).getFirst();
			Set<Pos> square = new HashSet<>();
			addStreet(square, plan.square(), Y);
			Pos entrance = SHAPES.get(hall.templateId(), hall.rotation()).at(hall.origin()).entrance();
			assertTrue(RoadNetwork.touches(entrance, square), name);
		});
	}

	@Test
	void streetsAreConnectedToTheSquare() {
		forEachPlan(SHAPES, (plan, name) -> {
			Set<Pos> streets = streetColumns(plan, 0);
			Set<Pos> reached = flood(new Pos(X, 0, Z), streets);
			assertEquals(streets, reached, name);
		});
	}

	@Test
	void mainStreetsEndAtTheExits() {
		forEachPlan(SHAPES, (plan, name) -> {
			int half = plan.site().capital() ? SettlementPlanner.HALF_CAPITAL : SettlementPlanner.HALF_VILLAGE;
			assertEquals(Set.of(new Exit(X + half, Z, 1, 0), new Exit(X - half, Z, -1, 0),
				new Exit(X, Z + half, 0, 1), new Exit(X, Z - half, 0, -1)), Set.copyOf(plan.exits()), name);
			assertEquals(4, plan.streets().stream().filter(Street::main).count());
			Set<Pos> streets = streetColumns(plan, 0);
			assertTrue(plan.exits().stream().allMatch(e -> streets.contains(new Pos(e.x(), 0, e.z()))), name);
		});
	}

	@Test
	void houseAndFieldCountsAreInRange() {
		Set<Integer> villageHouses = new HashSet<>();
		Set<Integer> capitalHouses = new HashSet<>();
		forEachPlan(SHAPES, (plan, name) -> {
			int houses = plots(plan, Building.HOUSE).size();
			int fields = plots(plan, Building.LARGE_FIELD).size();
			boolean capital = plan.site().capital();
			(capital ? capitalHouses : villageHouses).add(houses);
			assertTrue(houses >= (capital ? 30 : 10) && houses <= (capital ? 40 : 15), name + " houses " + houses);
			assertTrue(fields >= (capital ? 5 : 2) && fields <= (capital ? 6 : 3), name + " fields " + fields);
		});
		assertTrue(villageHouses.size() >= 4, villageHouses.toString());
		assertTrue(capitalHouses.size() >= 6, capitalHouses.toString());
	}

	@Test
	void startBuildingsHaveTheirLevels() {
		forEachPlan(SHAPES, (plan, name) -> {
			boolean capital = plan.site().capital();
			int beds = plots(plan, Building.HOUSE).size() * 3;
			assertEquals(List.of(capital ? 3 : beds >= 40 ? 2 : 1),
				plots(plan, Building.TOWN_HALL).stream().map(Plot::level).toList(), name);
			assertEquals(1, plots(plan, Building.STOREHOUSE).size(), name);
			assertEquals(capital ? 1 : 0, plots(plan, Building.WAREHOUSE).size(), name);
			assertEquals(capital ? 1 : 0, plots(plan, Building.TRAIN_STATION).size(), name);
		});
	}

	@Test
	void foodIsEnough() {
		forEachPlan(SHAPES, (plan, name) -> assertTrue(
			plots(plan, Building.LARGE_FIELD).size() * 40 >= plots(plan, Building.HOUSE).size() * 3 * 2, name));
	}

	@Test
	void wallIsClosedExceptAtGates() {
		forEachPlan(SHAPES, (plan, name) -> {
			if (!plan.site().capital()) {
				assertTrue(plan.wall().isEmpty());
				return;
			}
			assertEquals(4, plan.wall().stream().filter(p -> p.templateId().equals(GATE)).count());
			Set<Pos> closed = wallColumns(plan, true);
			assertFalse(reachesEdge(closed), name + " leaks with closed gates");
			Set<Pos> open = wallColumns(plan, false);
			for (WallPart part : plan.wall()) {
				if (part.templateId().equals(GATE)) {
					Template gate = SHAPES.get(GATE, part.rotation());
					gate.blocks().keySet().stream().filter(p -> p.y() == 1)
						.forEach(p -> open.add(new Pos(p.x() + part.origin().x(), 0, p.z() + part.origin().z())));
				}
			}
			assertTrue(reachesEdge(open), name + " has no way out");
		});
	}

	private static boolean reachesEdge(Set<Pos> walls) {
		Set<Pos> ground = new HashSet<>();
		for (int dx = -SettlementPlanner.HALF_CAPITAL; dx <= SettlementPlanner.HALF_CAPITAL; dx++) {
			for (int dz = -SettlementPlanner.HALF_CAPITAL; dz <= SettlementPlanner.HALF_CAPITAL; dz++) {
				ground.add(new Pos(X + dx, 0, Z + dz));
			}
		}
		ground.removeAll(walls);
		return flood(new Pos(X, 0, Z), ground).contains(new Pos(X + SettlementPlanner.HALF_CAPITAL, 0, Z));
	}

	private static Set<Pos> flood(Pos start, Set<Pos> allowed) {
		Set<Pos> reached = new HashSet<>(Set.of(start));
		Deque<Pos> frontier = new ArrayDeque<>(reached);
		while (!frontier.isEmpty()) {
			for (Pos next : frontier.poll().neighbours4()) {
				if (allowed.contains(next) && reached.add(next)) {
					frontier.add(next);
				}
			}
		}
		return reached;
	}

	@Test
	void everyWallPartFacesTheTown() {
		forEachPlan(SHAPES, (plan, name) -> {
			for (WallPart part : plan.wall()) {
				if (part.templateId().contains("corner")) {
					continue;
				}
				Pos entrance = SHAPES.get(part.templateId(), part.rotation()).at(part.origin()).entrance();
				Set<Pos> columns = columns(part.templateId(), part.origin(), part.rotation());
				int dx = entrance.x() - X;
				int dz = entrance.z() - Z;
				int depth = Math.max(Math.abs(dx), Math.abs(dz));
				int nearest = columns.stream()
					.mapToInt(p -> Math.max(Math.abs(p.x() - X), Math.abs(p.z() - Z))).min().orElseThrow();
				assertEquals(nearest, depth, name + " " + part);
			}
		});
	}

	@Test
	void stationThroatIsFree() {
		forEachPlan(SHAPES, (plan, name) -> {
			for (Plot station : plots(plan, Building.TRAIN_STATION)) {
				List<WorldPort> largest = ports(station, 5);
				Set<Pos> reserved = StationGeometry.reservedColumns(largest);
				Set<Pos> track = new HashSet<>(reserved);
				List<WorldPort> current = ports(station, 1);
				for (var node : StationGeometry.junctions(largest)) {
					track.addAll(StationGeometry.reservedColumns(current, node).stream()
						.filter(p -> between(p, node.position().x(), node.position().z(), current)).toList());
				}
				assertFalse(track.isEmpty());
				Set<Pos> used = streetColumns(plan, 0);
				plan.plots().stream().filter(p -> p != station).forEach(p -> used.addAll(columns(p)));
				used.addAll(wallColumns(plan, true));
				plan.plants().forEach(p -> used.add(new Pos(p.pos().x(), 0, p.pos().z())));
				assertFalse(overlap(track, used), name);
			}
		});
	}

	private static List<WorldPort> ports(Plot station, int level) {
		return StationGeometry.worldPorts(
			SHAPES.get(Building.TRAIN_STATION + "/level_" + level, station.rotation()).trackPorts(), station.origin());
	}

	private static boolean between(Pos column, double nodeX, double nodeZ, List<WorldPort> current) {
		return current.stream().anyMatch(port -> {
			CardinalDir out = port.outward();
			double fromPort = (column.x() + 0.5 - port.position().x()) * out.dx()
				+ (column.z() + 0.5 - port.position().z()) * out.dz();
			double toNode = (nodeX - port.position().x()) * out.dx() + (nodeZ - port.position().z()) * out.dz();
			return toNode > 0 && fromPort > 0 && fromPort <= toNode;
		});
	}

	@Test
	void noPlantBlocksADoorOrStreet() {
		forEachPlan(SHAPES, (plan, name) -> {
			Set<Pos> solid = streetColumns(plan, 0);
			solid.addAll(wallColumns(plan, true));
			Set<Pos> footprints = new HashSet<>();
			plan.plots().forEach(p -> footprints.addAll(columns(p)));
			solid.addAll(footprints);
			Set<Pos> nearHouses = grown(footprints, 3);
			Set<Pos> seen = new HashSet<>();
			for (Plant plant : plan.plants()) {
				Pos column = new Pos(plant.pos().x(), 0, plant.pos().z());
				assertFalse(solid.contains(column), name + " " + plant);
				assertFalse(plant.kind() == PlantKind.TREE && nearHouses.contains(column), name + " " + plant);
				assertTrue(seen.add(column), name + " two plants at " + column);
			}
		});
	}

	@Test
	void settlementsAreGreen() {
		forEachPlan(SHAPES, (plan, name) -> {
			for (PlantKind kind : PlantKind.values()) {
				assertTrue(plan.plants().stream().anyMatch(p -> p.kind() == kind), name + " has no " + kind);
			}
			assertTrue(plan.plants().stream().filter(p -> p.kind() == PlantKind.TREE).count()
				>= (plan.site().capital() ? 20 : 8), name);
		});
	}

	@Test
	void capitalHasOneOrTwoParks() {
		forEachPlan(SHAPES, (plan, name) -> {
			long paths = plan.streets().stream()
				.filter(s -> Math.min(s.maxX() - s.minX(), s.maxZ() - s.minZ()) == 1).count();
			assertTrue(plan.site().capital() ? paths >= 1 && paths <= 2 : paths == 0, name + " paths " + paths);
		});
	}

	@Test
	void variantsAreUsed() {
		TestShapes shapes = new TestShapes().box("test:small", 6, 8).box("test:wide", 9, 7)
			.variants(Building.HOUSE, "test:small", "test:wide");
		SettlementPlan plan = SettlementPlanner.plan(site(false, 3), shapes);
		Set<String> used = new HashSet<>();
		plots(plan, Building.HOUSE).forEach(p -> used.add(p.templateId()));
		assertEquals(Set.of("test:small", "test:wide"), used);
		assertNoOverlap(shapes, plan, "variants");
	}

	@Test
	void largerTemplatesStillFit() {
		TestShapes shapes = new TestShapes().box("civilizations:house/level_1", 11, 11);
		forEachPlan(shapes, (plan, name) -> {
			assertTrue(plots(plan, Building.HOUSE).size() >= (plan.site().capital() ? 30 : 10), name);
			assertNoOverlap(shapes, plan, name);
		});
	}

	@Test
	void oversizedTemplateIsReported() {
		for (String id : List.of("civilizations:house/level_1", "civilizations:large_field/level_1",
				"civilizations:town_hall/level_3", "civilizations:storehouse/level_1",
				"civilizations:warehouse/level_1")) {
			TestShapes shapes = new TestShapes().box(id, 120, 120);
			IllegalStateException e = assertThrows(IllegalStateException.class,
				() -> SettlementPlanner.plan(site(true, 1), shapes));
			assertTrue(e.getMessage().contains(id) && e.getMessage().contains("120"), e.getMessage());
		}
	}

	@Test
	void planIsDeterministic() {
		forEachPlan(SHAPES, (plan, name) ->
			assertEquals(plan, SettlementPlanner.plan(plan.site(), new TestShapes()), name));
		assertFalse(SettlementPlanner.plan(site(false, 1), SHAPES).plots()
			.equals(SettlementPlanner.plan(site(false, 2), SHAPES).plots()));
	}
}
