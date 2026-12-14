package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.StationGeometry;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.SearchResult.Found;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailSplineFitterTest {
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);
	private static final Vec3d START = new Vec3d(0.5, 64, 0.5);
	private static final Vec3d END = new Vec3d(400.5, 64, 0.5);

	private static Optional<FitResult> fitOver(TerrainProbe probe) {
		SearchResult result = RouteSearch.find(probe, START, CardinalDir.EAST, END, CardinalDir.WEST, Set.of(), LIMITS);
		return RailSplineFitter.fit(START, CardinalDir.EAST, END, CardinalDir.WEST, ((Found) result).path(), probe);
	}

	private static RailSpline spline(FitResult fit) {
		return new RailSpline(fit.segments());
	}

	@Test
	void endpointsAreExact() {
		FitResult fit = fitOver(FakeTerrain.flat()).orElseThrow();
		assertEquals(START, fit.segments().get(0).p0());
		assertEquals(END, fit.segments().get(fit.segments().size() - 1).p3());
	}

	@Test
	void leavesTheNodeStraightFor16Blocks() {
		RailSpline spline = spline(fitOver(FakeTerrain.flat()).orElseThrow());
		for (double s = 0; s <= 16; s += 0.5) {
			assertEquals(0.5, spline.sampleAt(s).z(), 0.01);
		}
	}

	@Test
	void gradeNeverPassesOneInTen() {
		FakeTerrain probe = FakeTerrain.withHeight((x, z) -> x >= 120 && x < 280 ? 124 : 64);
		RailSpline spline = spline(fitOver(probe).orElseThrow());
		for (int s = 0; s < spline.length() - 1; s++) {
			Vec3d a = spline.sampleAt(s);
			Vec3d b = spline.sampleAt(s + 1);
			double run = Math.hypot(b.x() - a.x(), b.z() - a.z());
			assertTrue(Math.abs(b.y() - a.y()) <= 0.10 * run + 1e-6);
		}
	}

	@Test
	void radiusIsAtLeast24() {
		List<Waypoint> zigZag = List.of(new Waypoint(24, 8, 64, false), new Waypoint(56, 56, 64, false),
			new Waypoint(88, 8, 64, false), new Waypoint(120, 56, 64, false), new Waypoint(152, 8, 64, false),
			new Waypoint(184, 8, 64, false));
		Optional<FitResult> fit = RailSplineFitter.fit(START, CardinalDir.EAST, new Vec3d(200.5, 64, 0.5),
			CardinalDir.WEST, zigZag, FakeTerrain.flat());
		assertTrue(StationGeometry.minRadius(spline(fit.orElseThrow()), 0.5) >= 24);
	}

	@Test
	void gradeChangesGradually() {
		FakeTerrain probe = FakeTerrain.withHeight((x, z) -> x >= 120 && x < 280 ? 104 : 64);
		RailSpline spline = spline(fitOver(probe).orElseThrow());
		int count = (int) spline.length() - 1;
		double[] grade = new double[count];
		for (int s = 0; s < count; s++) {
			Vec3d a = spline.sampleAt(s);
			Vec3d b = spline.sampleAt(s + 1);
			grade[s] = (b.y() - a.y()) / Math.hypot(b.x() - a.x(), b.z() - a.z());
		}
		for (int s = 0; s + 8 < count; s++) {
			assertTrue(Math.abs(grade[s + 8] - grade[s]) <= 0.02 + 1e-6);
		}
	}

	@Test
	void chordDoesNotCrossOcean() {
		FakeTerrain probe = FakeTerrain.withOcean((x, z) -> (x >> 4) >= 10 && (x >> 4) <= 14 && (z >> 4) >= -1 && (z >> 4) <= 1);
		FitResult fit = fitOver(probe).orElseThrow();
		RailSpline spline = spline(fit);
		for (int s = 0; s <= spline.length(); s++) {
			Vec3d p = spline.sampleAt(s);
			assertFalse(probe.ocean((int) Math.floor(p.x()), (int) Math.floor(p.z())));
		}
	}

	@Test
	void impossibleBendGivesEmpty() {
		Vec3d end = new Vec3d(0.5, 64, 8.5);
		Optional<FitResult> fit = RailSplineFitter.fit(START, CardinalDir.EAST, end, CardinalDir.EAST,
			List.of(new Waypoint(24, 8, 64, false)), FakeTerrain.flat());
		assertTrue(fit.isEmpty());
	}
}
