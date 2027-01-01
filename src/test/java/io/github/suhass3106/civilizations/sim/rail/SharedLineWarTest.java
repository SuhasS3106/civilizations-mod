package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SharedLineWarTest {
	private final DealScene scene = new DealScene();

	@Test
	void theHolderOfTheLandOwnsThePieceBelowTheTrack() {
		RailEdge edge = scene.open();

		RailMaintenance.checkLand(scene.state, chunk -> chunk.x() < 10 ? 1 : 2);

		assertEquals(edge.chunkIndex.size(), edge.landOwners.size());
		assertTrue(edge.landOwners.contains(1));
		assertTrue(edge.landOwners.contains(2));
		assertFalse(edge.divided);
	}

	@Test
	void landThatNobodyHoldsBelongsToTheLargestPayerAndUnreadyLandKeepsItsOwner() {
		RailEdge edge = scene.open();
		RailDeal deal = scene.deal(edge);

		RailMaintenance.checkLand(scene.state, chunk -> RailEdge.NONE);
		assertTrue(edge.landOwners.stream().allMatch(owner -> owner == deal.largestPayer()));

		RailMaintenance.checkLand(scene.state, chunk -> 2);
		RailMaintenance.checkLand(scene.state, chunk -> RailMaintenance.NOT_READY);
		assertTrue(edge.landOwners.stream().allMatch(owner -> owner == 2));
	}

	@Test
	void warClosesTheLineAndPeaceCanOpenItAgain() {
		RailEdge edge = scene.open();

		scene.war();
		scene.step();

		assertEquals(RailDeal.Stage.CLOSED, scene.deal(edge).stage);
		assertFalse(edge.open());
		assertTrue(edge.isSound());
	}
}
