package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class LineCrossingsTest {
	private static final int LANDS = 60;
	private static final double MOST_REFUSED = 0.35;
	private static final double TRAINS_TOUCH = 3.2;
	private static final double ROOM_FOR_A_TRAIN = 8;
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);

	private final RailNetwork network = new RailNetwork();

	private RailEdge addLine(List<CubicBezier3D> track, int tracks) {
		RailEdge line = new RailEdge(network.newId(), EdgeKind.MAIN, 1, 2, track);
		line.tracks = tracks;
		line.side = 1;
		line.status = EdgeStatus.ACTIVE;
		line.builtDistance = line.length();
		network.edges.add(line);
		return line;
	}

	private RailEdge addStraight(Vec3d from, Vec3d to, int tracks) {
		return addLine(List.of(CubicBezier3D.line(from, to)), tracks);
	}

	private boolean isSafe(RailEdge line) {
		return LineCrossings.of(network, line.id).areCrossedSafely(line.spline(), List.of(0.0));
	}

	@Test
	void aLineAtTheSameHeightCrossesOnlySteeply() {
		addStraight(new Vec3d(0, 64, 0), new Vec3d(400, 64, 0), 1);
		assertTrue(isSafe(addStraight(new Vec3d(200, 64, -200), new Vec3d(200, 64, 200), 1)));
		network.edges.removeLast();
		assertFalse(isSafe(addStraight(new Vec3d(0, 64, -100), new Vec3d(400, 64, 100), 1)));
	}

	@Test
	void aLineGoesOverOrUnderOnlyWithRoomForATrain() {
		addStraight(new Vec3d(0, 64, 0), new Vec3d(400, 64, 0), 1);
		for (int height : new int[] {-9, 9}) {
			assertTrue(isSafe(addStraight(new Vec3d(200, 64 + height, -200), new Vec3d(200, 64 + height, 200), 1)));
			network.edges.removeLast();
		}
		for (int height : new int[] {-5, 1, 5}) {
			assertFalse(isSafe(addStraight(new Vec3d(200, 64 + height, -200), new Vec3d(200, 64 + height, 200), 1)));
			network.edges.removeLast();
		}
	}

	@Test
	void linesSideBySideDoNotCross() {
		addStraight(new Vec3d(0, 64, 0), new Vec3d(400, 64, 0), 1);
		RailEdge beside = addStraight(new Vec3d(0, 64, RailEdge.TRACK_GAP), new Vec3d(400, 64, RailEdge.TRACK_GAP), 1);
		assertTrue(isSafe(beside));
		assertEquals(List.of(), LineCrossings.of(network, beside.id).flat(beside));
	}

	@Test
	void allTracksOfTwoLinesMeetInOneCrossing() {
		RailEdge old = addStraight(new Vec3d(0, 64, 0), new Vec3d(400, 64, 0), 3);
		RailEdge line = addStraight(new Vec3d(200, 64, -200), new Vec3d(200, 64, 200), 2);
		List<FlatCrossing> crossings = LineCrossings.of(network, line.id).flat(line);
		assertEquals(1, crossings.size());
		for (int lane = 0; lane < 3; lane++) {
			assertTrue(crossings.getFirst().range(old.id, lane).orElseThrow().contains(200), "old track " + lane);
		}
		for (int lane = 0; lane < 2; lane++) {
			assertTrue(crossings.getFirst().range(line.id, lane).orElseThrow().contains(200), "new track " + lane);
		}
	}

	@Test
	void aLongMeetingIsOneCrossing() {
		addStraight(new Vec3d(0, 64, 0), new Vec3d(800, 64, 0), 2);
		RailEdge line = addStraight(new Vec3d(300, 64, 0), new Vec3d(800, 64, 0), 1);
		List<FlatCrossing> crossings = LineCrossings.of(network, line.id).flat(line);
		assertEquals(1, crossings.size());
		assertTrue(crossings.getFirst().range(line.id, 0).orElseThrow().end() >= 500);
	}

	@Test
	void aCrossingKeepsItsNumberWhenTheLineGetsATrack() {
		addStraight(new Vec3d(0, 64, 0), new Vec3d(400, 64, 0), 1);
		RailEdge line = addStraight(new Vec3d(200, 64, -200), new Vec3d(200, 64, 200), 1);
		network.setCrossings(line.id, LineCrossings.of(network, line.id).flat(line));
		int id = network.crossings.getFirst().id();
		line.tracks = 2;
		network.setCrossings(line.id, LineCrossings.of(network, line.id).flat(line));
		assertEquals(List.of(id), network.crossings.stream().map(FlatCrossing::id).toList());
		assertTrue(network.crossings.getFirst().range(line.id, 1).isPresent());
		network.removeLine(line);
		assertEquals(List.of(), network.crossings);
	}

	private static FitOutcome plan(JunctionSpec from, JunctionSpec to, TerrainProbe land, int tracks, LineCrossings lines) {
		return LineSurvey.survey(new LineBrief(from, to, land, Set.of(), 16, tracks, 1, lines), LIMITS, Briefs::work);
	}

	@Test
	void aNewLineNeverGoesThroughAnOldLine() {
		Map<String, Integer> results = new TreeMap<>();
		int planned = 0;
		int refused = 0;
		for (int seed = 0; seed < LANDS; seed++) {
			network.edges.clear();
			RandomLand land = new RandomLand(seed);
			int oldTracks = 1 + seed % 3;
			int tracks = 1 + seed % 2;
			FitOutcome first = plan(LevelBridgeTest.station(land, 0, 0, CardinalDir.EAST),
				LevelBridgeTest.station(land, 700, 60, CardinalDir.WEST), land, oldTracks, LineCrossings.NONE);
			JunctionSpec north = LevelBridgeTest.station(land, 350, -350, CardinalDir.SOUTH);
			JunctionSpec south = LevelBridgeTest.station(land, 350, 380, CardinalDir.NORTH);
			if (first.fitIfAny().isEmpty() || plan(north, south, land, tracks, LineCrossings.NONE).fitIfAny().isEmpty()) {
				continue;
			}
			RailEdge old = addLine(first.fitIfAny().get().segments(), oldTracks);
			old.bridges = first.fitIfAny().get().bridges();
			planned++;
			switch (plan(north, south, land, tracks, LineCrossings.of(network, RailEdge.NONE))) {
				case FitOutcome.Fitted fitted -> {
					RailEdge line = addLine(fitted.fit().segments(), tracks);
					results.merge(howItCrosses(seed, old, line), 1, Integer::sum);
				}
				case FitOutcome.Unfit unfit -> {
					refused++;
					results.merge("UNFIT " + unfit.kind(), 1, Integer::sum);
				}
			}
		}
		assertTrue(planned >= LANDS / 2 && refused <= planned * MOST_REFUSED, planned + " planned " + results);
		assertTrue(results.keySet().containsAll(Set.of("flat", "over", "under")), results.toString());
	}

	private String howItCrosses(int seed, RailEdge old, RailEdge line) {
		String how = "around";
		List<FlatCrossing> flat = LineCrossings.of(network, line.id).flat(line);
		for (int lane : line.lanes()) {
			RailSpline track = line.spline(lane);
			for (double s = 0; s <= track.length(); s++) {
				Vec3d place = track.sampleAt(s);
				for (int oldLane : old.lanes()) {
					RailSpline other = old.spline(oldLane);
					double near = other.distanceNear(place);
					Vec3d there = other.sampleAt(near);
					if (there.horizontalDistance(place) >= TRAINS_TOUCH) {
						continue;
					}
					double at = s;
					boolean isHeld = flat.stream().anyMatch(crossing ->
						crossing.range(line.id, lane).filter(range -> range.contains(at)).isPresent()
							&& crossing.range(old.id, oldLane).filter(range -> range.contains(near)).isPresent());
					double above = place.y() - there.y();
					assertTrue(isHeld || Math.abs(above) >= ROOM_FOR_A_TRAIN,
						"land " + seed + ": the new line is " + above + " above the old line at " + place);
					how = isHeld ? "flat" : above > 0 ? "over" : "under";
				}
			}
		}
		return how;
	}
}
