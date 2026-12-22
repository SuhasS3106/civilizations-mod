package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.world.RoadPlan.Part;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoadPlannerTest {
	private static final int SEEDS = 12;
	private static final int BORDER = RoadPlanner.FREE_BORDER;
	private static final int TRACK_REACH = 28;
	private static final int EXIT_HALF = 48;
	private static final int BAND_FROM = 430;
	private static final int BAND_TO = 470;
	private static final int PORTAL = 4;
	private static final TestShapes SHAPES = new TestShapes();

	private record Cell(List<SettlementPlan> settlements, List<RoadPlan> roads) {
		SettlementSite site(SiteKey key) {
			return settlements.stream().map(SettlementPlan::site).filter(site -> site.key().equals(key)).findFirst().orElseThrow();
		}
	}

	private static Cell cell(long seed, WorldSampler sampler) {
		List<SettlementPlan> settlements = new SettlementSites(seed, sampler).inCell(0, 0).stream()
			.map(site -> SettlementPlanner.plan(site, SHAPES)).toList();
		return new Cell(settlements, RoadPlanner.plan(settlements, sampler));
	}

	private static FakeSampler hills() {
		return new FakeSampler().height((x, z) -> (int) Math.round(84 + 10 * Math.sin(x / 60.0) + 8 * Math.cos(z / 45.0)));
	}

	private static FakeSampler band(Land land, int height) {
		return new FakeSampler().land((x, z) -> inBand(x) ? land : Land.FARMLAND).height((x, z) -> inBand(x) ? height : 70);
	}

	private static boolean inBand(int x) {
		return x >= BAND_FROM && x < BAND_TO;
	}

	private static Set<SiteKey> reached(Cell cell) {
		Set<SiteKey> reached = new HashSet<>(Set.of(cell.settlements().getFirst().site().key()));
		for (int i = 0; i < cell.settlements().size(); i++) {
			for (RoadPlan road : cell.roads()) {
				if (reached.contains(road.from()) || reached.contains(road.to())) {
					reached.addAll(List.of(road.from(), road.to()));
				}
			}
		}
		return reached;
	}

	private static double distance(SettlementSite site, RoadColumn column) {
		return site.pad().distance(column.x(), column.z());
	}

	@Test
	void allSettlementsAreConnected() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, new FakeSampler());
			assertEquals(cell.settlements().size(), reached(cell).size(), "seed " + seed);
			assertEquals(cell.settlements().size() - 1, cell.roads().size(), "seed " + seed);
		}
	}

	@Test
	void riverGetsABridge() {
		int crossings = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, band(Land.RIVER, 55));
			assertEquals(cell.settlements().size(), reached(cell).size(), "seed " + seed);
			for (RoadPlan road : cell.roads()) {
				List<RoadColumn> wet = road.line().stream().filter(column -> inBand(column.x())).toList();
				assertTrue(wet.stream().allMatch(column -> column.bridge() && column.y() > 63), "seed " + seed);
				if (!wet.isEmpty()) {
					crossings++;
					Set<Part> parts = new HashSet<>(road.columns().stream().map(RoadColumn::part).toList());
					assertEquals(Set.of(Part.PATH, Part.DECK, Part.RAIL, Part.PILLAR), parts);
				}
			}
		}
		assertTrue(crossings >= SEEDS, "crossings " + crossings);
	}

	@Test
	void mountainGetsATunnelAndNoBridge() {
		int crossings = 0;
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, band(Land.ROCKY, 150));
			assertEquals(cell.settlements().size(), reached(cell).size(), "seed " + seed);
			for (RoadPlan road : cell.roads()) {
				assertTrue(road.columns().stream().noneMatch(RoadColumn::bridge), "seed " + seed);
				List<RoadColumn> inside = road.line().stream()
					.filter(column -> inBand(column.x() - PORTAL) && inBand(column.x() + PORTAL)).toList();
				assertEquals(List.of(), inside.stream().filter(column -> !column.tunnel() || column.y() > 72).toList(),
					"seed " + seed);
				if (!inside.isEmpty()) {
					crossings++;
					Set<Part> parts = new HashSet<>(road.columns().stream().map(RoadColumn::part).toList());
					assertEquals(Set.of(Part.PATH, Part.TUNNEL, Part.TUNNEL_LAMP, Part.TUNNEL_WALL), parts);
				}
			}
		}
		assertTrue(crossings >= SEEDS, "crossings " + crossings);
	}

	@Test
	void hillsGetNoBridge() {
		for (long seed = 0; seed < SEEDS; seed++) {
			for (RoadPlan road : cell(seed, hills()).roads()) {
				assertTrue(road.columns().stream().noneMatch(RoadColumn::bridge), "seed " + seed);
			}
		}
	}

	@Test
	void flatLandHasNoBridge() {
		assertTrue(cell(1, new FakeSampler()).roads().stream().flatMap(road -> road.columns().stream())
			.noneMatch(RoadColumn::bridge));
	}

	@Test
	void oceanHasNoRoad() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, band(Land.OCEAN, 40));
			assertFalse(cell.roads().isEmpty());
			for (RoadPlan road : cell.roads()) {
				assertTrue(road.columns().stream().noneMatch(column -> inBand(column.x())));
				assertEquals(cell.site(road.from()).x() < BAND_FROM, cell.site(road.to()).x() < BAND_FROM);
			}
		}
	}

	@Test
	void gradeIsAtMostOneInTwo() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, hills());
			assertFalse(cell.roads().isEmpty());
			for (RoadPlan road : cell.roads()) {
				List<RoadColumn> line = road.line();
				for (int i = 2; i < line.size(); i++) {
					assertTrue(Math.abs(line.get(i).y() - line.get(i - 2).y()) <= 1, "seed " + seed + " " + line.get(i));
				}
			}
		}
	}

	@Test
	void roadStartsAndEndsAtThePadHeight() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, hills());
			for (RoadPlan road : cell.roads()) {
				assertEquals(cell.site(road.from()).surfaceY(), road.line().getFirst().y());
				assertEquals(cell.site(road.to()).surfaceY(), road.line().getLast().y());
				assertEquals(0, distance(cell.site(road.from()), road.line().getFirst()));
				assertEquals(0, distance(cell.site(road.to()), road.line().getLast()));
			}
		}
	}

	@Test
	void columnsMakeOneSurface() {
		for (long seed = 0; seed < SEEDS; seed++) {
			for (RoadPlan road : cell(seed, hills()).roads()) {
				Map<Long, RoadColumn> columns = new HashMap<>();
				road.columns().forEach(column -> assertEquals(null,
					columns.put((long) column.x() << 32 | column.z() & 0xFFFFFFFFL, column)));
				for (int i = 1; i < road.line().size(); i++) {
					RoadColumn last = road.line().get(i - 1);
					RoadColumn next = road.line().get(i);
					assertEquals(1, Math.max(Math.abs(next.x() - last.x()), Math.abs(next.z() - last.z())));
				}
				for (RoadColumn column : road.columns()) {
					RoadColumn beside = columns.get((long) (column.x() + 1) << 32 | column.z() & 0xFFFFFFFFL);
					assertTrue(beside == null || Math.abs(beside.y() - column.y()) <= 1, column + " " + beside);
				}
			}
		}
	}

	@Test
	void roadDoesNotCrossAnotherPad() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, hills());
			for (RoadPlan road : cell.roads()) {
				for (SettlementPlan settlement : cell.settlements()) {
					assertTrue(road.columns().stream().allMatch(column -> distance(settlement.site(), column) > 0));
				}
			}
		}
	}

	@Test
	void roadsKeepAwayFromTheTrackOutsideAStation() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Cell cell = cell(seed, hills());
			for (SettlementPlan settlement : cell.settlements()) {
				SettlementSite site = settlement.site();
				assertTrue(cell.roads().stream().flatMap(road -> road.columns().stream())
					.allMatch(column -> distance(site, column) > TRACK_REACH
						|| Math.min(Math.abs(column.x() - site.x()), Math.abs(column.z() - site.z())) < EXIT_HALF),
					"seed " + seed + " " + site);
			}
		}
	}

	@Test
	void roadsDoNotTouchEachOther() {
		for (long seed = 0; seed < SEEDS; seed++) {
			List<RoadColumn> all = new ArrayList<>(cell(seed, hills()).roads().stream()
				.flatMap(road -> road.columns().stream()).toList());
			Set<Long> places = new HashSet<>();
			all.forEach(column -> places.add((long) column.x() << 32 | column.z() & 0xFFFFFFFFL));
			assertEquals(all.size(), places.size(), "seed " + seed);
		}
	}

	@Test
	void roadsStayFarInsideTheirCell() {
		for (long seed = 0; seed < SEEDS; seed++) {
			for (RoadPlan road : cell(seed, hills()).roads()) {
				for (RoadColumn column : road.columns()) {
					assertTrue(Math.min(column.x(), column.z()) > BORDER
						&& Math.max(column.x(), column.z()) < SettlementSites.CELL - BORDER, column.toString());
				}
			}
		}
	}

	@Test
	void roadsAreDeterministic() {
		assertEquals(cell(3, hills()).roads(), cell(3, hills()).roads());
		assertFalse(cell(3, hills()).roads().isEmpty());
	}

	@Test
	void aCellReadsFewHeights() {
		List<SettlementPlan> settlements = cell(5, hills()).settlements();
		Set<Long> columns = new HashSet<>();
		RoadPlanner.plan(settlements, new FakeSampler().height((x, z) -> {
			for (int gridX = Math.floorDiv(x, 16); gridX <= Math.ceilDiv(x, 16); gridX++) {
				for (int gridZ = Math.floorDiv(z, 16); gridZ <= Math.ceilDiv(z, 16); gridZ++) {
					columns.add((long) gridX << 32 | gridZ & 0xFFFFFFFFL);
				}
			}
			return hills().naturalY(x, z);
		}).rough((x, z) -> hills().roughY(x, z)));
		assertTrue(columns.size() > 100 && columns.size() <= 800, "columns " + columns.size());
	}
}
