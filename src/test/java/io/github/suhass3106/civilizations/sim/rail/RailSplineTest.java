package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

class RailSplineTest {
	static CubicBezier3D line(double x0, double y0, double z0, double x1, double y1, double z1) {
		return CubicBezier3D.line(new Vec3d(x0, y0, z0), new Vec3d(x1, y1, z1));
	}

	static RailSpline spline(CubicBezier3D... segments) {
		return new RailSpline(List.of(segments));
	}

	static RailSpline curved() {
		double k = 0.5523 * 30;
		return spline(new CubicBezier3D(new Vec3d(0, 0, 0), new Vec3d(k, 0, 0), new Vec3d(30, 0, 30 - k),
			new Vec3d(30, 0, 30)));
	}

	@Test
	void splitAtKeepsTheFirstPartOfTheCurve() {
		CubicBezier3D whole = new CubicBezier3D(new Vec3d(0, 0, 0), new Vec3d(10, 5, 0), new Vec3d(20, 5, 10),
			new Vec3d(30, 0, 10));
		CubicBezier3D part = whole.splitAt(0.4);
		assertEquals(whole.p0(), part.p0());
		for (double u = 0; u <= 1; u += 0.25) {
			Vec3d expected = whole.point(0.4 * u);
			Vec3d actual = part.point(u);
			assertEquals(expected.x(), actual.x(), 1e-9);
			assertEquals(expected.y(), actual.y(), 1e-9);
			assertEquals(expected.z(), actual.z(), 1e-9);
		}
	}

	@Test
	void straightLineLength() {
		assertEquals(10.0, spline(line(0, 0, 0, 10, 0, 0)).length(), 1e-6);
	}

	@Test
	void straightLineMidpoint() {
		assertEquals(5.0, spline(line(0, 0, 0, 10, 0, 0)).sampleAt(5).x(), 1e-6);
	}

	@Test
	void tangentIsUnit() {
		assertEquals(1.0, curved().tangentAt(7.3).length(), 1e-9);
	}

	@Test
	void arcLengthIsUniformOnACurve() {
		RailSpline s = curved();
		for (double d = 0; d + 1 < s.length(); d += 1) {
			assertEquals(1.0, s.sampleAt(d + 1).subtract(s.sampleAt(d)).length(), 0.01);
		}
	}

	@Test
	void sampleClampsOutsideTheCurve() {
		RailSpline s = curved();
		assertEquals(s.sampleAt(0), s.sampleAt(-5));
		assertEquals(s.sampleAt(s.length()), s.sampleAt(s.length() + 5));
	}

	@Test
	void twoSegmentsJoin() {
		RailSpline s = spline(line(0, 0, 0, 10, 0, 0), line(10, 0, 0, 10, 0, 7));
		Vec3d joint = s.sampleAt(10);
		assertEquals(10.0, joint.x(), 1e-6);
		assertEquals(0.0, joint.z(), 1e-6);
		assertEquals(17.0, s.length(), 1e-6);
		assertEquals(3.0, s.sampleAt(13).z(), 1e-6);
	}

	@Test
	void zeroLengthSegmentGivesNoNaN() {
		RailSpline s = spline(line(1, 2, 3, 1, 2, 3));
		assertFalse(Double.isNaN(s.tangentAt(0).x()));
		assertFalse(Double.isNaN(s.sampleAt(0).x()));
	}
}
