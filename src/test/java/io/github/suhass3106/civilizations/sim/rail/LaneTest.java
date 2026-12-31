package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LaneTest {
	private static final double SMALLEST_RADIUS = 48;
	private static final double QUARTER = 0.5522847498;

	private static RailEdge curvedLine() {
		double handle = SMALLEST_RADIUS * QUARTER;
		RailEdge line = new RailEdge(1, EdgeKind.MAIN, 2, 3, List.of(
			CubicBezier3D.line(new Vec3d(-100, 64, 0), new Vec3d(0, 66, 0)),
			new CubicBezier3D(new Vec3d(0, 66, 0), new Vec3d(handle, 66, 0),
				new Vec3d(SMALLEST_RADIUS, 66, SMALLEST_RADIUS - handle), new Vec3d(SMALLEST_RADIUS, 66, SMALLEST_RADIUS)),
			CubicBezier3D.line(new Vec3d(SMALLEST_RADIUS, 66, SMALLEST_RADIUS), new Vec3d(SMALLEST_RADIUS, 66, 200))));
		line.tracks = 5;
		return line;
	}

	private static void assertLanesAreParallel(RailEdge line) {
		RailSpline first = line.spline(0);
		for (int lane = 1; lane < line.tracks; lane++) {
			RailSpline beside = line.spline(lane);
			for (double s = 0; s <= beside.length(); s += 0.5) {
				Vec3d place = beside.sampleAt(s);
				Vec3d nearest = first.sampleAt(first.distanceNear(place));
				assertEquals(lane * RailEdge.TRACK_GAP, nearest.horizontalDistance(place), 0.05,
					"lane " + lane + " at " + s);
				assertEquals(nearest.y(), place.y(), 0.05, "height of lane " + lane + " at " + s);
			}
		}
	}

	@Test
	void lanesStayFourBlocksApartInTheSmallestCurve() {
		assertLanesAreParallel(curvedLine());
		RailEdge other = curvedLine();
		other.side = -1;
		assertLanesAreParallel(other);
	}

	@Test
	void theFirstLaneIsTheCentreCurve() {
		RailEdge line = curvedLine();
		assertEquals(line.segments, line.spline(0).segments());
		line.tracks = 1;
		assertEquals(line.segments, line.spline(0).segments());
	}

	@Test
	void newLanesGoToTheSideOfTheLine() {
		RailEdge line = curvedLine();
		assertEquals(4, line.spline(1).sampleAt(0).z(), 1e-6);
		line.side = -1;
		assertEquals(-4, line.spline(1).sampleAt(0).z(), 1e-6);
	}

	@Test
	void theBedGetsFourBlocksForEachTrack() {
		RailEdge line = curvedLine();
		assertEquals(new RailEdge.Bed(-2.5, 18.5), line.bed());
		line.side = -1;
		assertEquals(new RailEdge.Bed(-18.5, 2.5), line.bed());
		line.tracks = 1;
		assertEquals(new RailEdge.Bed(-2.5, 2.5), line.bed());
		assertTrue(line.bed().right() - line.bed().left() == 5);
	}
}
