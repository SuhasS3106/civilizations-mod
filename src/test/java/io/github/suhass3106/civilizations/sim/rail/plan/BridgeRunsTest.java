package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.LockedRun;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.Stretch;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BridgeRunsTest {
	private static final RailSpline EAST_LINE = line(new Vec3d(0, 64, 0.5), new Vec3d(400, 64, 0.5));
	private static final FakeTerrain RIVER = FakeTerrain.withRiver((x, z) -> x >= 200 && x < 206);

	private static RailSpline line(Vec3d from, Vec3d to) {
		return new RailSpline(List.of(CubicBezier3D.line(from, to)));
	}

	private static LockedRun alignOne(RailSpline spline, TerrainProbe probe, Set<Long> closed, CardinalDir startOut,
		CardinalDir endOut) {
		List<Stretch> stretches = BridgeRuns.stretches(spline, probe);
		assertEquals(1, stretches.size());
		return BridgeRuns.align(stretches.get(0), spline, probe, closed, startOut, endOut).orElse(null);
	}

	private static LockedRun run(CardinalDir axis, int cross, double startS, double endS) {
		Vec3d start = new Vec3d(startS, 64, cross + 0.5);
		Vec3d end = new Vec3d(endS, 64, cross + 0.5);
		if (axis == CardinalDir.SOUTH) {
			start = new Vec3d(cross + 0.5, 64, startS);
			end = new Vec3d(cross + 0.5, 64, endS);
		}
		return new LockedRun(axis, cross, start, end, startS, endS, 64);
	}

	@Test
	void riverGivesOneStretch() {
		List<Stretch> stretches = BridgeRuns.stretches(EAST_LINE, RIVER);
		assertEquals(1, stretches.size());
		assertEquals(200, stretches.get(0).sStart(), 1);
		assertEquals(206, stretches.get(0).sEnd(), 1);
	}

	@Test
	void narrowGapsJoin() {
		FakeTerrain probe = FakeTerrain.withRiver((x, z) -> x >= 200 && x <= 203 || x >= 205 && x <= 208);
		assertEquals(1, BridgeRuns.stretches(EAST_LINE, probe).size());
	}

	@Test
	void diagonalStretchPicksTheNearestAxis() {
		double angle = Math.toRadians(30);
		RailSpline spline = line(new Vec3d(0.5, 64, 0.5),
			new Vec3d(0.5 + 400 * Math.cos(angle), 64, 0.5 + 400 * Math.sin(angle)));
		LockedRun run = alignOne(spline, RIVER, Set.of(), CardinalDir.EAST, CardinalDir.WEST);
		assertEquals(CardinalDir.EAST, run.axis());
		assertEquals(run.crossCoord() + 0.5, run.start().z(), 1e-9);
		assertEquals(run.crossCoord() + 0.5, run.end().z(), 1e-9);
	}

	@Test
	void runHasFourBlocksOfMarginOnEachSide() {
		LockedRun run = alignOne(EAST_LINE, RIVER, Set.of(), CardinalDir.EAST, CardinalDir.WEST);
		assertEquals(196.5, run.start().x(), 1e-9);
		assertEquals(209.5, run.end().x(), 1e-9);
		assertEquals(64, run.flatY(), 1e-9);
	}

	@Test
	void crossAxisRunNearTheStationIsDropped() {
		RailSpline north = line(new Vec3d(0.5, 64, 400), new Vec3d(0.5, 64, 0));
		FakeTerrain northRiver = FakeTerrain.withRiver((x, z) -> z >= 360 && z < 366);
		assertEquals(null, alignOne(north, northRiver, Set.of(), CardinalDir.EAST, CardinalDir.SOUTH));
		FakeTerrain eastRiver = FakeTerrain.withRiver((x, z) -> x >= 34 && x < 40);
		LockedRun kept = alignOne(EAST_LINE, eastRiver, Set.of(), CardinalDir.EAST, CardinalDir.WEST);
		assertEquals(30, kept.startS(), 1);
	}

	@Test
	void closedCellDropsTheRun() {
		assertEquals(null, alignOne(EAST_LINE, RIVER, Set.of(ChunkKey.ofBlock(202, 0).packed()), CardinalDir.EAST,
			CardinalDir.WEST));
	}

	@Test
	void runsOnTheSameLineMerge() {
		List<LockedRun> runs = BridgeRuns.resolve(List.of(run(CardinalDir.EAST, 8, 100, 130),
			run(CardinalDir.EAST, 8, 150, 170)));
		assertEquals(1, runs.size());
		assertEquals(100, runs.get(0).startS(), 1e-9);
		assertEquals(170, runs.get(0).endS(), 1e-9);
	}

	@Test
	void closeRunsOnDifferentAxesKeepTheLonger() {
		LockedRun east = run(CardinalDir.EAST, 8, 100, 130);
		List<LockedRun> runs = BridgeRuns.resolve(List.of(run(CardinalDir.SOUTH, 3, 150, 162), east));
		assertEquals(List.of(east), runs);
	}

	@Test
	void farRunsStay() {
		List<LockedRun> runs = BridgeRuns.resolve(List.of(run(CardinalDir.EAST, 8, 100, 130),
			run(CardinalDir.SOUTH, 3, 200, 212)));
		assertEquals(2, runs.size());
		assertTrue(runs.get(0).startS() < runs.get(1).startS());
	}

	@Test
	void noRiverGivesNoStretch() {
		assertEquals(Optional.empty(), BridgeRuns.stretches(EAST_LINE, FakeTerrain.flat()).stream().findFirst());
	}
}
