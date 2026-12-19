package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class GroundShapeTest {
	private static final GroundPad PAD = new GroundPad(0, 0, 40, 40, 70);

	private static double surface(GroundShape shape, IntBinaryOperator natural, int x, int z) {
		return shape.at(x, z).map(GroundShape.Column::surfaceY).orElse((double) natural.applyAsInt(x, z));
	}

	private static double largestStep(List<GroundPad> pads, IntBinaryOperator natural) {
		GroundShape shape = new GroundShape(pads, natural);
		return IntStream.range(-300, 500)
			.mapToDouble(x -> Math.abs(surface(shape, natural, x + 1, 7) - surface(shape, natural, x, 7)))
			.max().orElseThrow();
	}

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
	void blendEndsAtItsReach() {
		GroundShape shape = new GroundShape(List.of(PAD), (x, z) -> 100);
		assertTrue(shape.at(40 + GroundShape.BLEND - 1, 0).isPresent());
		assertTrue(shape.at(40 + GroundShape.REACH, 0).isEmpty());
	}

	@Test
	void blendIsGentle() {
		assertTrue(largestStep(List.of(PAD), (x, z) -> 100) <= 1);
	}

	@Test
	void naturalCliffAtThePadIsSoftened() {
		assertTrue(largestStep(List.of(PAD), (x, z) -> Math.clamp(97 - 3 * (x - 40), 73, 97)) <= 1);
	}

	@Test
	void padsWithDifferentHeightsBlend() {
		List<GroundPad> pads = List.of(PAD, new GroundPad(256, 0, 40, 40, 90));
		assertTrue(largestStep(pads, (x, z) -> 100) <= 1);
		GroundShape shape = new GroundShape(pads, (x, z) -> 100);
		assertEquals(70, shape.at(40, 0).orElseThrow().surfaceY());
		assertEquals(90, shape.at(216, 0).orElseThrow().surfaceY());
	}

	@Test
	void outlineIsNotStraight() {
		GroundShape shape = new GroundShape(List.of(new GroundPad(0, 0, 112, 112, 70)), (x, z) -> 100);
		IntStream edge = IntStream.rangeClosed(-112, 112).map(z ->
			IntStream.range(112, 260).filter(x -> shape.at(x, z).orElseThrow().surfaceY() >= 71).findFirst().orElseThrow());
		var range = edge.summaryStatistics();
		assertTrue(range.getMax() - range.getMin() >= 10, range.toString());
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
