package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.LockedRun;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.Stretch;
import io.github.suhass3106.civilizations.sim.rail.plan.TrackLine.Knot;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BridgeRunsTest {
	private static final int LENGTH = 400;
	private static final Vec3d WEST_END = new Vec3d(0, 64, 0.5);
	private static final Vec3d EAST_END = new Vec3d(LENGTH, 64, 0.5);
	private static final TrackLine EAST_LINE = line(0);
	private static final FakeTerrain RIVER = FakeTerrain.withRiver((x, z) -> x >= 200 && x < 206);

	private static TrackLine line(double heading) {
		TrackPlan plan = TrackPlan.of(new Vec3d(0, 0, 0.5), heading, List.of(new double[] {LENGTH, 0}));
		return TrackLine.of(plan, List.of(new Knot(0, plan.pieceAt(0).at(0), heading, true).atHeight(64),
			new Knot(LENGTH, plan.pieceAt(LENGTH).at(LENGTH), heading, true).atHeight(64)));
	}

	private static LineBrief brief(TerrainProbe probe, Set<Long> closed, int tracks) {
		return new LineBrief(new JunctionSpec(WEST_END, CardinalDir.EAST), new JunctionSpec(EAST_END, CardinalDir.WEST),
			probe, closed, 16, tracks, 1, LineCrossings.NONE);
	}

	private static List<Stretch> stretches(TerrainProbe probe) {
		return BridgeRuns.stretches(EAST_LINE, brief(probe, Set.of(), 1), RailColumns.BANK_HEIGHT);
	}

	private static Optional<LockedRun> alignOne(TrackLine line, TerrainProbe probe, Set<Long> closed) {
		LineBrief brief = brief(probe, closed, 1);
		List<Stretch> stretches = BridgeRuns.stretches(line, brief, RailColumns.BANK_HEIGHT);
		assertEquals(1, stretches.size());
		return BridgeRuns.align(stretches.getFirst(), line, brief, RailColumns.BANK_HEIGHT);
	}

	private static LockedRun run(int cross, double startS, double endS) {
		return new LockedRun(CardinalDir.EAST, cross, new Vec3d(startS, 64, cross + 0.5),
			new Vec3d(endS, 64, cross + 0.5), startS, endS, 64, Double.POSITIVE_INFINITY);
	}

	@Test
	void riverGivesOneStretch() {
		List<Stretch> stretches = stretches(RIVER);
		assertEquals(1, stretches.size());
		assertEquals(200, stretches.getFirst().startS(), 1);
		assertEquals(206, stretches.getFirst().endS(), 1);
	}

	@Test
	void aLowDryDipNeedsNoBridgeAndADeepOneDoes() {
		assertTrue(stretches(FakeTerrain.withHeight((x, z) -> x >= 200 && x < 206 ? 57 : 64)).isEmpty());
		assertEquals(1, stretches(FakeTerrain.withHeight((x, z) -> x >= 200 && x < 206 ? 54 : 64)).size());
	}

	@Test
	void aLowDipBesideARiverDoesNotMakeTheBridgeLonger() {
		FakeTerrain probe = new FakeTerrain((x, z) -> x >= 206 && x < 300 ? 58 : 64, (x, z) -> false,
			(x, z) -> x >= 200 && x < 206);
		assertEquals(206, stretches(probe).getFirst().endS(), 1);
		assertEquals(209.5, alignOne(EAST_LINE, probe, Set.of()).orElseThrow().end().x(), 1e-9);
	}

	@Test
	void waterBelowTheOuterTrackNeedsABridgeForAllTracks() {
		FakeTerrain riverToTheSouth = FakeTerrain.withRiver((x, z) -> x >= 200 && x < 206 && z >= 7);
		assertTrue(stretches(riverToTheSouth).isEmpty());
		assertEquals(1, BridgeRuns.stretches(EAST_LINE, brief(riverToTheSouth, Set.of(), 3), RailColumns.BANK_HEIGHT).size());
	}

	@Test
	void narrowGapsJoin() {
		assertEquals(1, stretches(FakeTerrain.withRiver((x, z) -> x >= 200 && x <= 203 || x >= 205 && x <= 208)).size());
	}

	@Test
	void aSlantedTrackGetsNoBridge() {
		assertTrue(alignOne(line(Math.PI / 4), RIVER, Set.of()).isEmpty());
	}

	@Test
	void runHasFourBlocksOfMarginOnEachSide() {
		LockedRun run = alignOne(EAST_LINE, RIVER, Set.of()).orElseThrow();
		assertEquals(CardinalDir.EAST, run.axis());
		assertEquals(196.5, run.start().x(), 1e-9);
		assertEquals(209.5, run.end().x(), 1e-9);
		assertEquals(64, run.flatY(), 1e-9);
	}

	@Test
	void aBridgeDoesNotReachIntoTheLeadOutOfAStation() {
		assertTrue(alignOne(EAST_LINE, FakeTerrain.withRiver((x, z) -> x >= 18 && x < 24), Set.of()).isEmpty());
		assertTrue(alignOne(EAST_LINE, FakeTerrain.withRiver((x, z) -> x >= 24 && x < 30), Set.of()).isPresent());
	}

	@Test
	void closedCellDropsTheRun() {
		assertTrue(alignOne(EAST_LINE, RIVER, Set.of(ChunkKey.ofBlock(202, 0).packed())).isEmpty());
	}

	@Test
	void runsOnTheSameLineMerge() {
		assertEquals(List.of(run(8, 100, 170)), BridgeRuns.joined(List.of(run(8, 150, 170), run(8, 100, 130))));
	}

	@Test
	void farRunsAndRunsOnOtherLinesStay() {
		assertEquals(2, BridgeRuns.joined(List.of(run(8, 100, 130), run(8, 200, 212))).size());
		assertEquals(2, BridgeRuns.joined(List.of(run(8, 100, 130), run(11, 150, 160))).size());
	}

	@Test
	void noRiverGivesNoStretch() {
		assertTrue(stretches(FakeTerrain.flat()).isEmpty());
	}

	private static Optional<double[]> levels(double from, double[] wanted, double[] distances, double to) {
		double[] highest = new double[wanted.length];
		Arrays.fill(highest, Double.POSITIVE_INFINITY);
		return BridgeRuns.levels(from, wanted, new double[wanted.length], highest, distances, to, distance -> distance / 10);
	}

	@Test
	void aBridgeKeepsTheHeightThatItWantsWhenBothEndsCanReachIt() {
		assertArrayEquals(new double[] {66}, levels(64, new double[] {66}, new double[] {50, 50}, 68).orElseThrow());
	}

	@Test
	void eachBridgeGoesOnlyAsFarAsItsNeighboursNeed() {
		assertArrayEquals(new double[] {66, 69},
			levels(64, new double[] {64, 64}, new double[] {50, 30, 30}, 72).orElseThrow());
	}

	@Test
	void bridgesThatCannotMeetGiveNoHeights() {
		assertTrue(levels(64, new double[] {64}, new double[] {30, 30}, 72).isEmpty());
		assertTrue(levels(64, new double[] {}, new double[] {30}, 72).isEmpty());
	}
}
