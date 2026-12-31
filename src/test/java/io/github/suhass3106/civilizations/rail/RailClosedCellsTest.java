package io.github.suhass3106.civilizations.rail;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailClosedCellsTest {
	private final RailScene scene = new RailScene();
	private final int west = scene.station(0, 0, 1);
	private final int east = scene.station(1000, 0, 1);
	private final int south = scene.station(500, 600, 1);

	private boolean isClosed(int fromVillage, int toVillage, int x, int z) {
		Set<Long> closed = RailClosedCells.of(scene.state, scene.gate(fromVillage, CardinalDir.EAST).id(),
			scene.gate(toVillage, CardinalDir.WEST).id());
		return closed.contains(ChunkKey.ofBlock(x, z).packed());
	}

	@Test
	void anotherLineClosesNoCell() {
		scene.line(west, east);
		assertFalse(isClosed(west, south, 500, 0));
		assertFalse(isClosed(west, south, 200, 0));
	}

	@Test
	void theTracksOfOtherStationsAreClosed() {
		assertTrue(isClosed(west, south, 960, 0));
		assertFalse(isClosed(west, east, 960, 0));
	}
}
