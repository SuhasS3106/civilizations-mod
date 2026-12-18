package io.github.suhass3106.civilizations.sim.rail.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class BridgePierTest {
	private static final int TOP = 80;
	private static final int GROUND = 60;
	private static final int MAX_HEIGHT = 24;

	private static Map<Integer, String> at(int slice) {
		return BridgePier.blocks(slice, 0, 0, TOP, GROUND, MAX_HEIGHT);
	}

	@Test
	void pierIsThreeSlicesThickAndReachesTheGround() {
		for (int slice : new int[] {-1, 0, 1, 11, 12, 13}) {
			Map<Integer, String> column = at(slice);
			assertEquals(TOP - GROUND + 1, column.size(), "slice " + slice);
			assertTrue(column.values().stream().allMatch(BridgePier.PIER_BLOCKS::contains));
		}
	}

	@Test
	void footingStepsOutAtTheBottom() {
		Map<Integer, String> column = at(2);
		assertTrue(column.containsKey(GROUND));
		assertTrue(BridgePier.PIER_BLOCKS.contains(column.get(GROUND)));
	}

	@Test
	void archIsDeepNearThePiersAndThinInTheMiddle() {
		long nearPier = at(2).keySet().stream().filter(y -> y > GROUND + 5).count();
		long middle = at(6).keySet().stream().filter(y -> y > GROUND + 5).count();
		assertTrue(nearPier > middle, nearPier + " vs " + middle);
		assertEquals(BridgePier.ARCH_SLAB, at(6).get(TOP));
		assertEquals(1, at(6).size());
	}

	@Test
	void lowBridgeIsASolidWallBetweenPiers() {
		for (int slice = 0; slice < BridgePier.EVERY; slice++) {
			Map<Integer, String> column = BridgePier.blocks(slice, 0, 0, 64, 61, MAX_HEIGHT);
			assertEquals(4, column.size(), "slice " + slice);
			assertTrue(column.values().stream().allMatch(BridgePier.PIER_BLOCKS::contains));
		}
	}

	@Test
	void tallGapCutsThePierAtTheMaximumHeight() {
		Map<Integer, String> column = BridgePier.blocks(0, 0, 0, 100, 40, MAX_HEIGHT);
		assertEquals(MAX_HEIGHT, column.size());
		assertEquals(100 - MAX_HEIGHT + 1, column.keySet().stream().mapToInt(Integer::intValue).min().orElseThrow());
	}

	@Test
	void sameColumnAlwaysGetsTheSameBlocks() {
		assertEquals(BridgePier.blocks(0, 7, -3, TOP, GROUND, MAX_HEIGHT),
			BridgePier.blocks(0, 7, -3, TOP, GROUND, MAX_HEIGHT));
	}
}
