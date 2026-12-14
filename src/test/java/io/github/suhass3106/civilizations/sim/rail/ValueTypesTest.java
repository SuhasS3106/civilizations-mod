package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ValueTypesTest {
	@Test
	void crossOfXAndUpIsPlusZ() {
		assertEquals(new Vec3d(0, 0, 1), new Vec3d(1, 0, 0).cross(Vec3d.UP));
	}

	@Test
	void normalizeOfZeroIsZero() {
		assertEquals(Vec3d.ZERO, Vec3d.ZERO.normalize());
	}

	@Test
	void eastTurnsToSouthClockwise() {
		assertEquals(CardinalDir.SOUTH, CardinalDir.EAST.rotate(1));
		assertEquals(CardinalDir.WEST, CardinalDir.EAST.rotate(-2));
	}

	@Test
	void northVectorIsMinusZ() {
		assertEquals(new Vec3d(0, 0, -1), CardinalDir.NORTH.vector());
	}

	@Test
	void chunkOfNegativeBlock() {
		assertEquals(new ChunkKey(-1, 1), ChunkKey.ofBlock(-1, 17));
	}

	@Test
	void packedRoundTrip() {
		ChunkKey k = new ChunkKey(-123, 4567);
		assertEquals(k, ChunkKey.unpack(k.packed()));
	}
}
