package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GridCellTest {
	private record Cell(int x, int z) implements GridCell {
	}

	@Test
	void theDistanceIsInCells() {
		assertEquals(5, new Cell(-1, 2).distance(new Cell(2, -2)));
		assertEquals(0, new Cell(3, 3).distance(new Cell(3, 3)));
	}
}
