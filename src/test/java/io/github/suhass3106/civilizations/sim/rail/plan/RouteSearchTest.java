package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.Found;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.NotFound;
import java.util.List;
import java.util.Set;
import java.util.function.LongPredicate;
import org.junit.jupiter.api.Test;

class RouteSearchTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final Vec3d END = new Vec3d(400.5, 64, 0.5);

	private static SearchResult find(TerrainProbe probe, Set<Long> closed, SearchLimits limits) {
		return RouteSearch.find(eastward(probe, closed), limits);
	}

	private static LineBrief eastward(TerrainProbe probe, Set<Long> closed) {
		return Briefs.single(START, CardinalDir.EAST, END, CardinalDir.WEST, probe, closed);
	}

	private static SearchResult findVia(TerrainProbe probe, int viaX, int viaZ) {
		return RouteSearch.findVia(eastward(probe, Set.of()), viaX, viaZ, LIMITS, 1, unlimited(), new HardPlaces());
	}

	private static List<Waypoint> path(SearchResult result) {
		return ((Found) result).path();
	}

	private static double length(List<Waypoint> path) {
		double total = 0;
		for (int i = 1; i < path.size(); i++) {
			total += Math.hypot(path.get(i).x() - path.get(i - 1).x(), path.get(i).z() - path.get(i - 1).z());
		}
		return total;
	}

	@Test
	void flatGroundGivesANearlyStraightPath() {
		List<Waypoint> path = path(find(FakeTerrain.flat(), Set.of(), LIMITS));
		double straight = Math.hypot(path.get(0).x() - path.get(path.size() - 1).x(),
			path.get(0).z() - path.get(path.size() - 1).z());
		assertTrue(length(path) <= 1.1 * straight);
	}

	@Test
	void oceanWallWithAGapGoesThroughTheGap() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 192 && x < 224 && !(z >= 96 && z < 128));
		List<Waypoint> path = path(find(probe, Set.of(), LIMITS));
		assertTrue(path.stream().noneMatch(w -> probe.ocean(w.x(), w.z())));
		assertTrue(path.stream().anyMatch(w -> w.x() >= 192 && w.x() < 224 && w.z() >= 96 && w.z() < 128));
	}

	@Test
	void foreignLandIsClosedAndTheLandOfAPartnerIsOpen() {
		LineBrief direct = eastward(FakeTerrain.flat(), Set.of());
		LongPredicate foreign = chunk -> {
			ChunkKey at = ChunkKey.unpack(chunk);
			return at.x() >= 12 && at.x() < 14 && !(at.z() >= 6 && at.z() < 8);
		};
		List<Waypoint> around = path(RouteSearch.find(direct.over(foreign), LIMITS));
		assertTrue(around.stream().noneMatch(w -> foreign.test(ChunkKey.ofBlock(w.x(), w.z()).packed())));
		assertTrue(length(path(RouteSearch.find(direct, LIMITS))) < length(around));
	}

	@Test
	void noLandPathFails() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 192 && x < 224);
		assertEquals(new NotFound("no land route"), find(probe, Set.of(), LIMITS));
	}

	@Test
	void riverBandIsCrossed() {
		FakeTerrain probe = FakeTerrain.withRiver((x, z) -> x >= 192 && x < 240);
		List<Waypoint> path = path(find(probe, Set.of(), LIMITS));
		assertTrue(path.stream().anyMatch(Waypoint::river));
	}

	@Test
	void crossesADiagonalRiverOnACardinalHeading() {
		FakeTerrain probe = FakeTerrain.withRiver((x, z) -> Math.abs(x - z - 200) < 20);
		List<Waypoint> path = path(find(probe, Set.of(), LIMITS));
		for (int i = 1; i < path.size(); i++) {
			Waypoint a = path.get(i - 1);
			Waypoint b = path.get(i);
			if (b.river()) {
				assertTrue(a.x() == b.x() || a.z() == b.z());
			}
		}
	}

	@Test
	void aRiverThatCanOnlyBeCrossedDiagonallyGivesNoRoute() {
		FakeTerrain probe = FakeTerrain.withRiver((x, z) -> x >= 192 && x < 208);
		Set<Long> closed = allClosedBut((cx, cz) -> cz == 0 && (cx <= 10 || cx >= 23)
			|| cx == 11 && cz == 1 || cx == 12 && cz == 2 || cx == 13 && cz == 3
			|| cz == 3 && cx >= 14 && cx <= 20 || cx == 21 && cz == 2 || cx == 22 && cz == 1);
		assertInstanceOf(Found.class, find(FakeTerrain.flat(), closed, LIMITS));
		assertEquals(new NotFound(RouteSearch.NO_ROUTE), find(probe, closed, LIMITS));
	}

	@Test
	void turnsAreAtLeastThreeCellsApart() {
		SearchResult result = RouteSearch.find(
			Briefs.eastward(START, new Vec3d(400.5, 64, 32.5), FakeTerrain.flat()), LIMITS);
		List<Waypoint> path = path(result);
		int lastTurn = -10;
		for (int i = 2; i < path.size(); i++) {
			if (heading(path.get(i - 2), path.get(i - 1)) != heading(path.get(i - 1), path.get(i))) {
				assertTrue(i - lastTurn >= 3, "turns at steps " + lastTurn + " and " + i);
				lastTurn = i;
			}
		}
	}

	private static int heading(Waypoint a, Waypoint b) {
		return Integer.signum(b.x() - a.x()) * 3 + Integer.signum(b.z() - a.z());
	}

	@Test
	void kinkAroundOneClosedCellIsRefused() {
		Set<Long> closed = allClosedBut((cx, cz) -> cz == 0 && cx != 12 || cx == 12 && cz == 1);
		assertTrue(find(FakeTerrain.flat(), closed, LIMITS) instanceof NotFound);
	}

	private static Set<Long> allClosedBut(java.util.function.BiPredicate<Integer, Integer> open) {
		Set<Long> closed = new java.util.HashSet<>();
		for (int cx = -15; cx <= 40; cx++) {
			for (int cz = -16; cz <= 16; cz++) {
				if (!open.test(cx, cz)) {
					closed.add(new ChunkKey(cx, cz).packed());
				}
			}
		}
		return closed;
	}

	@Test
	void prefersAValleyToAHill() {
		FakeTerrain probe = FakeTerrain.withHeight((x, z) -> {
			boolean hill = x >= 160 && x < 240 && z >= -48 && z < 48;
			return hill ? 124 : 64;
		});
		List<Waypoint> path = path(find(probe, Set.of(), LIMITS));
		assertTrue(path.stream().mapToInt(Waypoint::groundY).max().orElseThrow() < 100);
	}

	@Test
	void closedCellsAreAvoided() {
		Set<Long> closed = new java.util.HashSet<>();
		for (int cz = -2; cz <= 2; cz++) {
			closed.add(new ChunkKey(12, cz).packed());
		}
		List<Waypoint> path = path(find(FakeTerrain.flat(), closed, LIMITS));
		assertFalse(path.stream().anyMatch(w -> closed.contains(new ChunkKey(w.x() >> 4, w.z() >> 4).packed())));
	}

	@Test
	void tooManyNodesStops() {
		assertEquals(new NotFound("route too long"),
			find(FakeTerrain.flat(), Set.of(), new SearchLimits(10, 4096)));
	}

	private static NodeBudget unlimited() {
		return new NodeBudget(Long.MAX_VALUE);
	}

	@Test
	void runOutOfOneGivesTheSamePathAsToday() {
		SearchResult runOut = RouteSearch.find(eastward(FakeTerrain.flat(), Set.of()), LIMITS, 1, unlimited());
		assertEquals(find(FakeTerrain.flat(), Set.of(), LIMITS), runOut);
	}

	@Test
	void runOutOfThreeGoesStraightForThreeCells() {
		List<Waypoint> path = path(RouteSearch.find(Briefs.single(START, CardinalDir.EAST, new Vec3d(0.5, 64, 400.5),
			CardinalDir.NORTH, FakeTerrain.flat(), Set.of()), LIMITS, 3, unlimited()));
		for (int i = 0; i < 3; i++) {
			assertEquals(i + 1, path.get(i).x() >> 4);
			assertEquals(0, path.get(i).z() >> 4);
		}
		for (int i = 1; i <= 3; i++) {
			assertEquals(0, path.get(path.size() - i).x() >> 4);
			assertEquals(25 - i, path.get(path.size() - i).z() >> 4);
		}
	}

	@Test
	void closedRunOutCellFailsTheTry() {
		Set<Long> closed = Set.of(new ChunkKey(2, 0).packed());
		assertInstanceOf(NotFound.class,
			RouteSearch.find(eastward(FakeTerrain.flat(), closed), LIMITS, 3, unlimited()));
	}

	@Test
	void viaPathPassesTheViaCellOnce() {
		List<Waypoint> path = path(findVia(FakeTerrain.flat(), 200, 160));
		assertEquals(1, path.stream().filter(w -> w.x() >> 4 == 12 && w.z() >> 4 == 10).count());
		assertTrue(length(path) > 400);
	}

	@Test
	void viaPathHasNoSharpTurnAtTheVia() {
		List<Waypoint> path = path(findVia(FakeTerrain.flat(), 200, 160));
		for (int i = 1; i < path.size() - 1; i++) {
			double ax = path.get(i).x() - path.get(i - 1).x();
			double az = path.get(i).z() - path.get(i - 1).z();
			double bx = path.get(i + 1).x() - path.get(i).x();
			double bz = path.get(i + 1).z() - path.get(i).z();
			assertTrue(ax * bx + az * bz > 0, "turn of 90 degrees or more at " + path.get(i));
		}
	}

	@Test
	void viaPathsKeepTurnsThreeCellsApart() {
		List<int[]> vias = new java.util.ArrayList<>();
		for (int x = -100; x <= 500; x += 37) {
			for (int z = -300; z <= 300; z += 41) {
				vias.add(new int[] {x, z});
			}
		}
		int checked = 0;
		for (int[] via : vias) {
			SearchResult result = findVia(FakeTerrain.flat(), via[0], via[1]);
			if (!(result instanceof Found found)) {
				continue;
			}
			checked++;
			List<Waypoint> path = found.path();
			int lastTurn = -10;
			for (int i = 2; i < path.size(); i++) {
				if (heading(path.get(i - 2), path.get(i - 1)) != heading(path.get(i - 1), path.get(i))) {
					assertTrue(i - lastTurn >= 3, "via " + via[0] + "," + via[1] + ": turns at " + lastTurn + " and " + i);
					lastTurn = i;
				}
			}
		}
		assertTrue(checked > vias.size() / 2, "paths checked: " + checked);
	}

	@Test
	void closedLastRunOutCellFailsTheTry() {
		Set<Long> closed = Set.of(new ChunkKey(3, 0).packed());
		assertInstanceOf(NotFound.class,
			RouteSearch.find(eastward(FakeTerrain.flat(), closed), LIMITS, 3, unlimited()));
	}

	@Test
	void viaInOceanIsNotFound() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> x >= 192 && x < 208 && z >= 160 && z < 176);
		assertInstanceOf(NotFound.class, findVia(probe, 200, 160));
	}

	@Test
	void emptyBudgetFailsWithTheBudgetReason() {
		assertEquals(new NotFound(RouteSearch.OUT_OF_BUDGET), 
			RouteSearch.find(eastward(FakeTerrain.flat(), Set.of()), LIMITS, 1, new NodeBudget(10)));
	}

	@Test
	void pathStartsAndEndsAtTheLeadOutCells() {
		List<Waypoint> path = path(find(FakeTerrain.flat(), Set.of(), LIMITS));
		assertEquals(1, path.get(0).x() >> 4);
		assertEquals((400 - 16) >> 4, path.get(path.size() - 1).x() >> 4);
	}
}
