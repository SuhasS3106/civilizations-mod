package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class ExploredChunksTest {
	private static final int RADIUS = ExploredChunks.REVEAL_RADIUS;

	@Test
	void revealsADiscAcrossNegativeCoordinates() {
		ExploredChunks explored = new ExploredChunks(Set.of());
		assertTrue(explored.revealAround(-3, 2));
		assertTrue(explored.contains(-3 - RADIUS, 2));
		assertTrue(explored.contains(-3, 2 - RADIUS));
		assertFalse(explored.contains(-3 - RADIUS, 2 - RADIUS));
		assertFalse(explored.contains(-3 + RADIUS + 1, 2));
	}

	@Test
	void theRevisionChangesOnlyWithNewLand() {
		ExploredChunks explored = new ExploredChunks(Set.of());
		explored.revealAround(0, 0);
		int revision = explored.revision();
		assertFalse(explored.revealAround(0, 0));
		assertEquals(revision, explored.revision());
		assertTrue(explored.revealAround(1, 0));
		assertNotEquals(revision, explored.revision());
	}

	@Test
	void packedChunksStayTheSame() {
		ExploredChunks explored = new ExploredChunks(Set.of("s:0:0:0"));
		explored.revealAround(-100, 70);
		explored.revealAround(1000, -4000);
		ExploredChunks loaded = ExploredChunks.unpack(explored.pack(), explored.districts());
		assertEquals(explored, loaded);
		assertTrue(loaded.contains(1000, -4000));
	}

	@Test
	void aCopyDoesNotFollowTheOriginal() {
		ExploredChunks explored = new ExploredChunks(Set.of());
		explored.revealAround(0, 0);
		ExploredChunks copy = explored.copy();
		explored.revealAround(20, 0);
		assertFalse(copy.contains(20, 0));
	}

	@Test
	void damagedDataIsRefused() {
		assertThrows(IllegalArgumentException.class, () -> ExploredChunks.unpack(new long[3], Set.of()));
	}
}
