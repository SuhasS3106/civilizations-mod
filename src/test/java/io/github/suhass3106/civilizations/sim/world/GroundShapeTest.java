package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GroundShapeTest {
	private static final GroundPad PAD = new GroundPad(0, 0, 40, 40, 70);

	@Test
	void distanceIsZeroInsideAndEuclideanOutside() {
		assertEquals(0, PAD.distance(40, -40));
		assertEquals(7, PAD.distance(-47, 12));
		assertEquals(5, PAD.distance(43, 44));
	}

	@Test
	void padIsFlat() {
		GroundShape shape = new GroundShape(List.of(PAD), (x, z) -> 100);
		for (int x = -40; x <= 40; x += 5) {
			assertEquals(new GroundShape.Column(70, 1), shape.at(x, 40).orElseThrow());
		}
	}

	@Test
	void slopeWidthGrowsWithTheHeightDifference() {
		assertTrue(new GroundShape(List.of(PAD), (x, z) -> 72).at(40 + 8, 0).isEmpty());
		assertTrue(new GroundShape(List.of(PAD), (x, z) -> 90).at(40 + 39, 0).isPresent());
		assertTrue(new GroundShape(List.of(PAD), (x, z) -> 90).at(40 + 40, 0).isEmpty());
		assertTrue(new GroundShape(List.of(PAD), (x, z) -> 200).at(40 + 64, 0).isEmpty());
	}

	@Test
	void slopeNeverSteps() {
		GroundShape shape = new GroundShape(List.of(PAD), (x, z) -> 100);
		double last = 70;
		for (int x = 41; x < 100; x++) {
			double next = shape.at(x, 0).orElseThrow().surfaceY();
			assertTrue(next >= last && next - last <= 1.0);
			last = next;
		}
	}

	@Test
	void overlappingSlopesUseTheNearestPad() {
		GroundShape shape = new GroundShape(List.of(PAD, new GroundPad(120, 0, 40, 40, 70)), (x, z) -> 110);
		assertEquals(shape.at(50, 0), new GroundShape(List.of(PAD), (x, z) -> 110).at(50, 0));
		assertEquals(shape.at(59, 0).orElseThrow().surfaceY(), shape.at(61, 0).orElseThrow().surfaceY(), 1e-9);
	}

	@Test
	void densityIsSolidBelowAndAirAbove() {
		GroundShape.Column full = new GroundShape.Column(70, 1);
		assertEquals(4.0, GroundShape.density(full, 70));
		assertEquals(4.0, GroundShape.density(full, 58));
		assertEquals(0.0, GroundShape.density(full, 57));
		assertEquals(-4.0, GroundShape.density(full, 71));
	}
}
