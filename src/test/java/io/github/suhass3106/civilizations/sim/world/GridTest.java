package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import org.junit.jupiter.api.Test;

class GridTest {
	@Test
	void aPlaceWestOfZeroIsInTheCellBeforeZero() {
		assertEquals(-1, Grid.cell(-0.5, 64));
		assertEquals(0, Grid.cell(63.9, 64));
		assertEquals(IntPair.key(-1, 1), Grid.keyAt(new Vec3d(-0.5, 70, 64), 64));
	}

	@Test
	void eachPairHasItsOwnKey() {
		assertNotEquals(IntPair.key(1, -1), IntPair.key(-1, 1));
		assertNotEquals(IntPair.key(0, -1), IntPair.key(-1, -1));
	}
}
