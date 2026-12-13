package io.github.suhass3106.civilizations.sim.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EntranceSideTest {
	private static Set<Pos> square(int size) {
		Set<Pos> out = new HashSet<>();
		for (int x = 0; x < size; x++) {
			for (int z = 0; z < size; z++) {
				out.add(new Pos(x, 0, z));
			}
		}
		return out;
	}

	@Test
	void southEdgePointsSouth() {
		assertEquals(Optional.of(new Pos(0, 0, 1)), EntranceSide.outward(square(3), new Pos(1, 1, 2)));
	}

	@Test
	void outwardPicksFirstOutsideSideInFixedOrder() {
		assertEquals(Optional.of(new Pos(0, 0, -1)), EntranceSide.outward(square(3), new Pos(0, 1, 0)));
	}

	@Test
	void insideHasNoOutward() {
		assertEquals(Optional.empty(), EntranceSide.outward(square(3), new Pos(1, 1, 1)));
	}
}
