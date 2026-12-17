package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlanTraceTest {
	@Test
	void straightFlatTrackHasNoProblems() {
		PlanTrace trace = PlanTrace.of(List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(40, 64, 0))));
		assertEquals(40, trace.points().size(), 1);
		assertTrue(trace.points().stream().noneMatch(p -> p.tight() || p.steep()));
	}

	@Test
	void sharpCornerIsTight() {
		Vec3d a = new Vec3d(0, 64, 0);
		Vec3d corner = new Vec3d(10, 64, 0);
		Vec3d b = new Vec3d(10, 64, 10);
		PlanTrace trace = PlanTrace.of(List.of(new CubicBezier3D(a, corner, corner, b)));
		assertTrue(trace.points().stream().anyMatch(PlanTrace.Point::tight));
	}

	@Test
	void sharpHilltopIsTightButStraightOnTheMap() {
		Vec3d a = new Vec3d(0, 64, 0);
		Vec3d top = new Vec3d(10, 70, 0);
		Vec3d b = new Vec3d(20, 64, 0);
		PlanTrace trace = PlanTrace.of(List.of(new CubicBezier3D(a, top, top, b)));
		PlanTrace.Point sharpest = trace.sharpest().orElseThrow();
		assertTrue(sharpest.tight());
		assertFalse(sharpest.tightOnTheMap());
	}

	@Test
	void steepRampIsSteep() {
		PlanTrace trace = PlanTrace.of(List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(40, 84, 0))));
		assertTrue(trace.points().stream().allMatch(PlanTrace.Point::steep));
		assertFalse(trace.points().stream().anyMatch(PlanTrace.Point::tight));
	}
}
