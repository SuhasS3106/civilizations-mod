package io.github.suhass3106.civilizations.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SurfaceLevelsTest {
	private static final int WRAP = 2048;

	private static int level(int x, int z) {
		return Math.floorMod(x * 31 + z * 17, 384) - 64;
	}

	@Test
	void aKnownColumnIsNotComputedAgain() {
		SurfaceLevels levels = new SurfaceLevels();
		AtomicInteger computed = new AtomicInteger();
		for (int round = 0; round < 3; round++) {
			assertEquals(-40, levels.at(-16, 32, () -> {
				computed.incrementAndGet();
				return -40;
			}));
		}
		assertEquals(1, computed.get());
	}

	@Test
	void columnsThatShareAnEntryKeepTheirOwnLevels() {
		SurfaceLevels levels = new SurfaceLevels();
		for (int x : new int[] {0, WRAP, -WRAP, 29_999_984, -29_999_984}) {
			for (int z : new int[] {0, WRAP, -WRAP, 29_999_984, -29_999_984}) {
				assertEquals(level(x, z), levels.at(x, z, () -> level(x, z)));
				assertEquals(level(x, z), levels.at(x, z, () -> level(x, z)));
			}
		}
	}

	@Test
	void threadsReadCorrectLevels() {
		SurfaceLevels levels = new SurfaceLevels();
		assertTrue(IntStream.range(0, 400_000).parallel().allMatch(i -> {
			int x = (i % 600 - 300) * 16;
			int z = (i / 600 - 300) * 4;
			return levels.at(x, z, () -> level(x, z)) == level(x, z);
		}));
	}
}
