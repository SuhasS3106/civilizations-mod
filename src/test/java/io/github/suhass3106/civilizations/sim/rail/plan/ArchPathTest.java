package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArchPathTest {
	private static final Vec3d A = new Vec3d(16.5, 64, 0.5);
	private static final Vec3d B = new Vec3d(184.5, 64, 0.5);

	@Test
	void archStartsAtAAndEndsAtB() {
		List<Waypoint> path = ArchPath.between(FakeTerrain.flat(), A, B, Math.toRadians(120), 64, 1).orElseThrow();
		assertEquals(16, path.getFirst().x(), 1);
		assertEquals(184, path.getLast().x(), 1);
		assertEquals(0, path.getLast().z(), 1);
	}

	@Test
	void archBulgesToTheChosenSide() {
		List<Waypoint> left = ArchPath.between(FakeTerrain.flat(), A, B, Math.toRadians(60), 40, -1).orElseThrow();
		List<Waypoint> right = ArchPath.between(FakeTerrain.flat(), A, B, Math.toRadians(60), 40, 1).orElseThrow();
		assertTrue(left.stream().mapToInt(Waypoint::z).min().orElseThrow() < -20);
		assertTrue(right.stream().mapToInt(Waypoint::z).max().orElseThrow() > 20);
	}

	@Test
	void pointsAreSixteenBlocksApartAlongTheArch() {
		List<Waypoint> path = ArchPath.between(FakeTerrain.flat(), A, B, Math.toRadians(120), 64, 1).orElseThrow();
		double walked = 0;
		for (int i = 1; i < path.size(); i++) {
			walked += Math.hypot(path.get(i).x() - path.get(i - 1).x(), path.get(i).z() - path.get(i - 1).z());
		}
		double expected = ArchPath.length(168, Math.toRadians(120), 64);
		assertEquals(expected, walked, expected * 0.05);
	}

	@Test
	void archThatCannotCloseIsEmpty() {
		assertTrue(ArchPath.between(FakeTerrain.flat(), A, B, Math.toRadians(30), 400, 1).isEmpty());
	}

	@Test
	void longArchOnARampFitsWithAnEvenClimb() {
		FakeTerrain ramp = FakeTerrain.withHeight((x, z) -> 64 + Math.max(0, Math.min(40, x / 5)));
		Vec3d start = new Vec3d(0.5, 64, 0.5);
		Vec3d end = new Vec3d(200.5, 104, 0.5);
		List<Waypoint> path = ArchPath.between(ramp, A, B, Math.toRadians(130), 64, 1).orElseThrow();
		FitOutcome outcome = RailSplineFitter.attempt(start, CardinalDir.EAST, end, CardinalDir.WEST, path, ramp,
			Set.of(), 16);
		assertInstanceOf(FitOutcome.Fitted.class, outcome, outcome.toString());
	}
}
