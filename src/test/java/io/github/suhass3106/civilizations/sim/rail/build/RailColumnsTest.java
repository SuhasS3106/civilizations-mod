package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class RailColumnsTest {
	private static final ChunkKey ORIGIN = new ChunkKey(0, 0);

	private static RailSpline alongX(double y) {
		return new RailSpline(List.of(CubicBezier3D.line(new Vec3d(-40, y, 8), new Vec3d(60, y, 8))));
	}

	private static List<Column> columns(RailSpline spline, ChunkKey chunk, double s0, double s1, RailTerrain terrain) {
		return columns(spline, List.of(), chunk, s0, s1, terrain);
	}

	private static List<Column> columns(RailSpline spline, List<BridgeSpan> bridges, ChunkKey chunk, double s0,
			double s1, RailTerrain terrain) {
		RailEdge line = new RailEdge(1, EdgeKind.MAIN, 1, 2, spline.segments());
		line.bridges = bridges;
		return RailColumns.of(line, chunk, s0, s1, terrain);
	}

	private static Set<ColumnCase> kinds(List<Column> columns) {
		return columns.stream().map(Column::kind).collect(Collectors.toSet());
	}

	@Test
	void bedTopRoundsDown() {
		assertEquals(64.25, RailColumns.bedTop(64.30), 1e-9);
		assertEquals(64.0, RailColumns.bedTop(64.0), 1e-9);
	}

	@Test
	void flatGroundIsAtGrade() {
		List<Column> columns = columns(alongX(64.3), ORIGIN, 0, 200, FakeRailTerrain.flat(64));
		assertEquals(Set.of(ColumnCase.AT_GRADE), kinds(columns));
	}

	@Test
	void sevenAboveIsATunnel() {
		List<Column> columns = columns(alongX(64), ORIGIN, 0, 200, FakeRailTerrain.flat(71));
		assertEquals(Set.of(ColumnCase.TUNNEL), kinds(columns));
	}

	@Test
	void aHighDryPlaceIsABankAndAVeryHighOneIsABridge() {
		assertEquals(Set.of(ColumnCase.EMBANKMENT),
			kinds(columns(alongX(64), ORIGIN, 0, 200, FakeRailTerrain.flat(50))));
		assertEquals(Set.of(ColumnCase.BRIDGE), kinds(columns(alongX(64), ORIGIN, 0, 200, FakeRailTerrain.flat(46))));
	}

	@Test
	void fiveBelowIsABridgeOnASpan() {
		BridgeSpan span = new BridgeSpan(0, 100, CardinalDir.EAST, 8, BridgeStyle.SIMPLE);
		assertEquals(Set.of(ColumnCase.BRIDGE),
			kinds(columns(alongX(64), List.of(span), ORIGIN, 0, 200, FakeRailTerrain.flat(59))));
	}

	@Test
	void waterIsABridge() {
		FakeRailTerrain terrain = FakeRailTerrain.flat(64);
		for (int x = -40; x < 60; x++) {
			terrain.setWater(x, 7);
			terrain.setWater(x, 8);
		}
		List<Column> columns = columns(alongX(64), ORIGIN, 0, 200, terrain);
		assertEquals(Set.of(ColumnCase.BRIDGE), kinds(columns));
	}

	@Test
	void diagonalBedHasNoHoles() {
		RailSpline spline = new RailSpline(List.of(CubicBezier3D.line(new Vec3d(-20, 64, -20), new Vec3d(40, 64, 40))));
		double s0 = 20;
		double s1 = 50;
		List<Column> columns = columns(spline, ORIGIN, s0, s1, FakeRailTerrain.flat(64));
		Set<Long> found = columns.stream().map(c -> key(c.x(), c.z())).collect(Collectors.toSet());
		double inv = 1 / Math.sqrt(2);
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				double cx = x + 0.5;
				double cz = z + 0.5;
				double along = (cx + 20 + cz + 20) * inv;
				double lateral = Math.abs(cx - cz) * inv;
				if (lateral <= 1.5 && along > s0 + 0.25 && along <= s1) {
					assertTrue(found.contains(key(x, z)), "hole at " + x + "," + z);
				}
			}
		}
	}

	@Test
	void columnsOutsideTheWindowAreSkipped() {
		List<Column> columns = columns(alongX(64.3), ORIGIN, 45, 50, FakeRailTerrain.flat(64));
		assertFalse(columns.isEmpty());
		assertTrue(columns.stream().allMatch(c -> c.s() > 45 && c.s() <= 50));
		assertTrue(columns.stream().allMatch(c -> c.x() >= 4 && c.x() <= 10));
	}

	@Test
	void cuttingWidensWithDepth() {
		List<Column> columns = columns(alongX(64), ORIGIN, 0, 200, FakeRailTerrain.flat(68));
		assertEquals(Set.of(ColumnCase.CUTTING), kinds(columns));
		double widest = columns.stream().mapToDouble(Column::outside).max().orElseThrow();
		double depth = 4;
		assertTrue(widest > depth - 1 && widest <= depth + 1e-9, "widest " + widest);
	}

	@Test
	void columnsAreSortedByS() {
		List<Column> columns = columns(alongX(64.3), ORIGIN, 0, 200, FakeRailTerrain.flat(64));
		for (int i = 1; i < columns.size(); i++) {
			assertTrue(columns.get(i - 1).s() <= columns.get(i).s());
		}
	}

	private static final RailSpline CENTRED = new RailSpline(
		List.of(CubicBezier3D.line(new Vec3d(-40, 64, 8.5), new Vec3d(60, 64, 8.5))));

	private static boolean hasColumnAt(List<Column> columns, int z) {
		return columns.stream().anyMatch(c -> c.x() == 5 && c.z() == z);
	}

	@Test
	void cantileverSpanWidensTheColumns() {
		BridgeSpan span = new BridgeSpan(0, 200, CardinalDir.EAST, 8, BridgeStyle.CANTILEVER);
		List<Column> columns = columns(CENTRED, List.of(span), ORIGIN, 0, 200, FakeRailTerrain.flat(64));
		assertTrue(hasColumnAt(columns, 5));
		assertTrue(hasColumnAt(columns, 11));
	}

	@Test
	void withoutASpanTheWidthIsUnchanged() {
		List<Column> columns = columns(CENTRED, ORIGIN, 0, 200, FakeRailTerrain.flat(64));
		assertFalse(hasColumnAt(columns, 4));
		assertFalse(hasColumnAt(columns, 12));
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
