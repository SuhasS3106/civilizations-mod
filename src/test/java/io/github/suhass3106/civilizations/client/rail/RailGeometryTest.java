package io.github.suhass3106.civilizations.client.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.client.rail.Quad.Part;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class RailGeometryTest {
	private static final RailSpline LINE = new RailSpline(List.of(
		CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(30, 64, 0))));
	private static final double K = 0.5523;
	private static final RailSpline QUARTER = new RailSpline(List.of(new CubicBezier3D(
		new Vec3d(30, 64, 0), new Vec3d(30, 64, 30 * K), new Vec3d(30 * K, 64, 30), new Vec3d(0, 64, 30))));

	private static long count(List<Quad> quads, Part part) {
		return quads.stream().filter(q -> q.part() == part).count();
	}

	@Test
	void thirtyBlocksHaveFortySleepers() {
		assertEquals(40, count(RailGeometry.window(LINE, 0, 30), Part.SLEEPER) / 6);
	}

	@Test
	void everyVertexIsNearTheCentreLine() {
		for (Quad quad : RailGeometry.window(LINE, 0, 30)) {
			for (Vec3d v : quad.corners()) {
				assertTrue(Math.abs(v.z()) <= RailGeometry.BALLAST_WIDTH / 2 + 1e-9, "vertex " + v);
			}
		}
	}

	@Test
	void zeroBuiltDistanceGivesNoQuads() {
		assertTrue(RailGeometry.window(LINE, 0, 0).isEmpty());
	}

	@Test
	void railsFollowACurve() {
		for (Quad quad : RailGeometry.window(QUARTER, 0, QUARTER.length())) {
			if (quad.part() != Part.RAIL) {
				continue;
			}
			for (Vec3d v : quad.corners()) {
				double radius = Math.hypot(v.x(), v.z());
				assertEquals(30, radius, RailGeometry.GAUGE / 2 + RailGeometry.RAIL_WIDTH, "vertex " + v);
			}
		}
	}

	@Test
	void sleeperTopIsAtTheCurveHeight() {
		double top = RailGeometry.window(LINE, 0, 30).stream()
			.filter(q -> q.part() == Part.SLEEPER)
			.flatMap(q -> q.corners().stream())
			.mapToDouble(Vec3d::y)
			.max()
			.orElseThrow();
		assertEquals(64 + RailGeometry.SLEEPER_HEIGHT, top, 1e-9);
	}
}
