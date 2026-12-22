package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.world.RoadPlan.Part;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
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
	void roadHasANarrowSlope() {
		GroundShape shape = new GroundShape(List.of(), List.of(new RoadColumn(0, 0, 80, Part.PATH)), (x, z) -> 100);
		assertEquals(new GroundShape.Column(80, 1), shape.at(0, 0).orElseThrow());
		double last = 80;
		for (int x = 1; x <= GroundShape.ROAD_SLOPE; x++) {
			GroundShape.Column column = shape.at(x, 0).orElseThrow();
			assertTrue(column.surfaceY() > last && column.surfaceY() < 100 && column.weight() < 1, column.toString());
			last = column.surfaceY();
		}
		assertTrue(shape.at(GroundShape.ROAD_SLOPE + 1, 0).isEmpty());
	}

	@Test
	void bridgeDoesNotChangeTheGround() {
		GroundShape shape = new GroundShape(List.of(), List.of(new RoadColumn(0, 0, 80, Part.DECK)), (x, z) -> 60);
		assertTrue(shape.at(0, 0).isEmpty());
	}

	@Test
	void tunnelDoesNotChangeTheGround() {
		GroundShape shape = new GroundShape(List.of(), List.of(new RoadColumn(0, 0, 80, Part.TUNNEL)), (x, z) -> 120);
		assertTrue(shape.at(0, 0).isEmpty());
	}

	@Test
	void roadNearAPadSlopesToTheGroundOfThePad() {
		GroundShape pad = new GroundShape(List.of(PAD), (x, z) -> 100);
		GroundShape both = new GroundShape(List.of(PAD), List.of(new RoadColumn(140, 0, 75, Part.PATH)), (x, z) -> 100);
		assertEquals(75, both.at(140, 0).orElseThrow().surfaceY());
		assertEquals(pad.at(150, 0), both.at(150, 0));
		assertTrue(both.at(142, 0).orElseThrow().surfaceY() < pad.at(142, 0).orElseThrow().surfaceY());
	}

	@Test
	void densityIsSolidBelowAndAirAbove() {
		GroundShape.Fill full = new GroundShape(List.of(PAD), (x, z) -> 100).fill(0, 0).orElseThrow();
		assertEquals(4.0, full.density(70));
		assertEquals(4.0, full.density(58));
		assertEquals(0.0, full.density(57));
		assertEquals(-4.0, full.density(71));
	}

	@Test
	void raisedGroundIsSolidDownToTheNaturalGround() {
		GroundShape.Fill raised = new GroundShape(List.of(PAD), (x, z) -> 40).fill(0, 0).orElseThrow();
		assertEquals(4.0, raised.density(41));
		assertEquals(4.0, raised.density(28));
		assertEquals(0.0, raised.density(27));
	}

	@Test
	void aquiferSeesGroundUnderTheSeaAsSeabed() {
		int seaLevel = 63;
		int aquiferOffset = 8;
		assertTrue(new GroundShape.Column(62.9, 0.5).preliminaryY() + aquiferOffset < seaLevel);
		assertEquals(seaLevel, new GroundShape.Column(63, 0.5).preliminaryY() + aquiferOffset);
	}
}
