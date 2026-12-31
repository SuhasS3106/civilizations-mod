package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AreaTest {
	private static final Area AREA = Area.between(4, 10, -2, 7);

	@Test
	void theEdgesAreInside() {
		assertTrue(AREA.contains(-2, 7));
		assertTrue(AREA.contains(4, 10));
	}

	@Test
	void eachSideHasAnEnd() {
		assertFalse(AREA.contains(-3, 8));
		assertFalse(AREA.contains(5, 8));
		assertFalse(AREA.contains(0, 6));
		assertFalse(AREA.contains(0, 11));
	}

	@Test
	void anAreaCoversAllItsBlocks() {
		assertEquals(new Area(-2, 7, 4, 10),
			Area.covering(Set.of(new Pos(4, 60, 7), new Pos(-2, 70, 9), new Pos(0, 0, 10))));
	}
}
