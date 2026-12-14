package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class RouteChainTest {
	private static RailSpline lineX(double from, double to) {
		return RailSplineTest.spline(RailSplineTest.line(from, 0, 0, to, 0, 0));
	}

	@Test
	void lengthIsTheSum() {
		assertEquals(30.0, new RouteChain(List.of(lineX(0, 10), lineX(0, 20)), List.of(false, false)).length(), 1e-6);
	}

	@Test
	void sampleCrossesTheBoundary() {
		RouteChain c = new RouteChain(List.of(lineX(0, 10), lineX(10, 30)), List.of(false, false));
		assertEquals(12.0, c.sampleAt(12).x(), 1e-6);
	}

	@Test
	void reversedEdgeStartsAtItsEnd() {
		assertEquals(10.0, new RouteChain(List.of(lineX(0, 10)), List.of(true)).sampleAt(0).x(), 1e-6);
	}

	@Test
	void reversedEdgeTangentPointsInTravelDirection() {
		assertEquals(-1.0, new RouteChain(List.of(lineX(0, 10)), List.of(true)).tangentAt(3).x(), 1e-9);
	}

	@Test
	void partAtBoundaryBelongsToTheNextPart() {
		RouteChain c = new RouteChain(List.of(lineX(0, 10), lineX(0, 20)), List.of(false, false));
		assertEquals(1, c.partAt(10.0));
		assertEquals(10.0, c.startOf(1), 1e-9);
		assertEquals(1, c.partAt(99));
	}
}
