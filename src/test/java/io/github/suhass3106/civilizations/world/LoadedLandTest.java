package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LoadedLandTest {
	private final Set<List<Integer>> seen = new HashSet<>();

	private static boolean cornerWithout(int missingX, int missingZ) {
		return LoadedLand.allChunks(15, 15, 17, 17, (x, z) -> x != missingX || z != missingZ);
	}

	private boolean remember(int x, int z) {
		return seen.add(List.of(x, z));
	}

	@Test
	void oneMissingCornerIsEnoughToRefuse() {
		assertFalse(cornerWithout(0, 0));
		assertFalse(cornerWithout(0, 1));
		assertFalse(cornerWithout(1, 0));
		assertFalse(cornerWithout(1, 1));
	}

	@Test
	void allFourChunksAreAccepted() {
		assertTrue(LoadedLand.allChunks(15, 15, 17, 17, this::remember));
		assertEquals(Set.of(List.of(0, 0), List.of(0, 1), List.of(1, 0), List.of(1, 1)), seen);
	}

	@Test
	void negativePlacesUseTheCorrectChunk() {
		assertTrue(LoadedLand.allChunks(-1, -1, -1, -1, this::remember));
		assertEquals(Set.of(List.of(-1, -1)), seen);
	}
}
