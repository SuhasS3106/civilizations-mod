package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RiverDrainageTest {
	private static final int HALF_WIDTH = 3;

	private static byte at(RiverDrainage drainage, int cellX, int cellZ) {
		int side = RiverDrainage.TILE_CELLS;
		byte[] tile = drainage.tile(Math.floorDiv(cellX, side), Math.floorDiv(cellZ, side));
		return tile[Math.floorMod(cellZ, side) * side + Math.floorMod(cellX, side)];
	}

	private static void assertFlows(RiverDrainage drainage, int cellX, int cellZ, int dx, int dz) {
		byte encoded = at(drainage, cellX, cellZ);
		assertTrue(encoded != RiverDrainage.STILL, "still at " + cellX + ", " + cellZ);
		double angle = RiverDrainage.decode(encoded);
		double agreement = Math.cos(angle) * dx + Math.sin(angle) * dz;
		assertTrue(agreement > 0.8, "agreement " + agreement + " at " + cellX + ", " + cellZ);
	}

	private static Land straight(int x, int z, int west, int east) {
		if (x < west || x > east) {
			return Land.OCEAN;
		}
		return Math.abs(z) <= HALF_WIDTH ? Land.RIVER : Land.FARMLAND;
	}

	@Test
	void riverFlowsToItsOnlyOcean() {
		RiverDrainage drainage = new RiverDrainage((x, z) ->
			x > 300 ? Land.FARMLAND : straight(x, z, 0, 300));
		assertFlows(drainage, 10, 0, -1, 0);
		assertFlows(drainage, 150, 2, -1, 0);
		assertFlows(drainage, 299, -3, -1, 0);
	}

	@Test
	void riverBetweenTwoOceansFlowsToTheNearerOne() {
		RiverDrainage drainage = new RiverDrainage((x, z) -> straight(x, z, 0, 400));
		assertFlows(drainage, 100, 0, -1, 0);
		assertFlows(drainage, 300, 0, 1, 0);
	}

	@Test
	void riverWithoutAnOceanIsStill() {
		RiverDrainage drainage = new RiverDrainage((x, z) ->
			Math.abs(z) <= HALF_WIDTH && x >= 0 && x <= 50 ? Land.RIVER : Land.FARMLAND);
		assertEquals(RiverDrainage.STILL, at(drainage, 25, 0));
	}

	@Test
	void oceanAndLandAreStill() {
		RiverDrainage drainage = new RiverDrainage((x, z) -> straight(x, z, 0, 400));
		assertEquals(RiverDrainage.STILL, at(drainage, -5, 0));
		assertEquals(RiverDrainage.STILL, at(drainage, 20, 20));
	}

	@Test
	void riverPastTheReachIsStill() {
		RiverDrainage drainage = new RiverDrainage((x, z) -> x < 0 ? Land.OCEAN
			: Math.abs(z) <= HALF_WIDTH ? Land.RIVER : Land.FARMLAND);
		assertFlows(drainage, RiverDrainage.REACH_CELLS - 10, 0, -1, 0);
		assertEquals(RiverDrainage.STILL, at(drainage, RiverDrainage.REACH_CELLS + 10, 0));
	}

	@Test
	void flowFollowsABend() {
		RiverDrainage drainage = new RiverDrainage((x, z) -> {
			if (x < 0) {
				return Land.OCEAN;
			}
			boolean east = Math.abs(z) <= HALF_WIDTH && x <= 100 + HALF_WIDTH;
			boolean south = Math.abs(x - 100) <= HALF_WIDTH && z >= 0 && z <= 200;
			return east || south ? Land.RIVER : Land.FARMLAND;
		});
		assertFlows(drainage, 100, 150, 0, -1);
		assertFlows(drainage, 50, 0, -1, 0);
	}

	@Test
	void flowIsTheSameOnBothSidesOfATileBorder() {
		RiverDrainage drainage = new RiverDrainage((x, z) -> straight(x, z, 0, 4 * RiverDrainage.TILE_CELLS));
		int border = RiverDrainage.TILE_CELLS;
		assertEquals(at(drainage, border - 1, 0), at(drainage, border, 0));
		assertArrayEquals(drainage.tile(1, 0), drainage.tile(1, 0));
	}

	@Test
	void anglesSurviveTheEncoding() {
		for (double angle = -Math.PI; angle < Math.PI; angle += 0.1) {
			byte encoded = RiverDrainage.encode(angle);
			assertTrue(encoded != RiverDrainage.STILL);
			assertEquals(1, Math.cos(RiverDrainage.decode(encoded) - angle), 0.001);
		}
	}
}
