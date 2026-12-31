package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class JointsTest {
	private static final double LENGTH = 1000;
	private static final Joints ONE_PLACE = new Joints(List.of(new Range(0, 415), new Range(585, LENGTH)));

	private static RailEdge line(int tracks, Joints joints) {
		RailEdge line = new RailEdge(1, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(LENGTH, 64, 0))));
		line.tracks = tracks;
		line.setJoints(joints);
		return line;
	}

	private static double apart(RailEdge line, int lane, double x) {
		RailSpline track = line.spline(lane);
		return track.sampleAt(track.distanceNear(new Vec3d(x, 64, 0))).horizontalDistance(new Vec3d(x, 64, 0));
	}

	@Test
	void aSingleLineWithAPlaceToPassHasTwoLanesAndOneTrack() {
		RailEdge line = line(1, ONE_PLACE);
		assertEquals(List.of(0, 1), line.lanes());
		assertEquals(List.of(0, 1), line.openLanes());
		assertEquals(1, line.tracks);
		assertEquals(List.of(0), line.lanesToKeepRight(true));
		assertEquals(List.of(1), line.lanesToKeepRight(false));
	}

	@Test
	void theLanesAreOneTrackOutsideThePlaceAndFourBlocksApartInIt() {
		RailEdge line = line(1, ONE_PLACE);
		for (double x : new double[] {0, 100, 375, 625, LENGTH}) {
			assertEquals(0, apart(line, 1, x), 1e-6, "at " + x);
		}
		for (double x : new double[] {415, 500, 585}) {
			assertEquals(RailEdge.TRACK_GAP, apart(line, 1, x), 1e-3, "at " + x);
		}
	}

	@Test
	void noCurveOfAJointIsTighterThanAWideLinePermits() {
		for (int tracks = 2; tracks <= 5; tracks++) {
			RailEdge line = line(tracks, new Joints(List.of(new Range(300, 700))));
			for (int lane = 1; lane < tracks; lane++) {
				double radius = StationGeometry.minRadius(line.spline(lane), 4);
				assertTrue(radius >= 48, tracks + " tracks, lane " + lane + ": " + radius);
			}
		}
	}

	@Test
	void eachLaneKnowsWhereItsJointsAre() {
		RailEdge line = line(3, new Joints(List.of(new Range(300, 700))));
		for (int lane : line.lanes()) {
			Range joint = line.jointsOn(lane).getFirst();
			assertEquals(300, line.spline(lane).sampleAt(joint.start()).x(), 0.2);
			assertEquals(700, line.spline(lane).sampleAt(joint.end()).x(), 0.2);
		}
	}

	@Test
	void aSingleLineWithPlacesUsesOnePlaceOfTheGate() {
		RailEdge line = line(1, ONE_PLACE);
		assertEquals(Gate.placeAt(line, 0, 1), Gate.placeAt(line, 1, 1));
		assertEquals(Gate.placeAt(line, 0, 2), Gate.placeAt(line, 1, 2));
	}
}
