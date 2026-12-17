package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class RailNodeLabelTest {
	private static final RailNode NORTH = new RailNode(1, new Vec3d(-470, 66, -738), CardinalDir.NORTH, 2, 7);
	private static final RailNode SOUTH = new RailNode(2, new Vec3d(-470, 66, -606), CardinalDir.SOUTH, 2, 7);

	@Test
	void labelNamesTheNodeTheVillageAndTheWayTheTrackLeaves() {
		assertEquals("#1 village 2, track leaves north, 12 blocks away", RailNodeLabel.describe(NORTH, -470, -726));
	}

	@Test
	void titleMatchesTheNodeList() {
		assertEquals("#1 village 2 north", RailNodeLabel.title(NORTH));
	}

	@Test
	void nearestPicksTheClosestNode() {
		assertEquals(SOUTH, RailNodeLabel.nearest(List.of(NORTH, SOUTH), -460, -620).orElseThrow());
	}

	@Test
	void nearestOfNoNodesIsEmpty() {
		assertTrue(RailNodeLabel.nearest(List.of(), 0, 0).isEmpty());
	}
}
