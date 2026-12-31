package io.github.suhass3106.civilizations.sim.rail;

import java.util.List;

public record ChunkKey(int x, int z) {
	public static ChunkKey ofBlock(int blockX, int blockZ) {
		return new ChunkKey(blockX >> 4, blockZ >> 4);
	}

	public ChunkKey moved(int dx, int dz) {
		return new ChunkKey(x + dx, z + dz);
	}

	public List<ChunkKey> sides() {
		return List.of(moved(1, 0), moved(-1, 0), moved(0, 1), moved(0, -1));
	}

	public int centreBlockX() {
		return (x << 4) + 8;
	}

	public int centreBlockZ() {
		return (z << 4) + 8;
	}

	public long packed() {
		return (x & 0xFFFFFFFFL) | ((long) z << 32);
	}

	public static ChunkKey unpack(long packed) {
		return new ChunkKey((int) packed, (int) (packed >> 32));
	}
}
