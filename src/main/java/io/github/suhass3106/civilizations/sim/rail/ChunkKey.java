package io.github.suhass3106.civilizations.sim.rail;

public record ChunkKey(int x, int z) {
	public static ChunkKey ofBlock(int blockX, int blockZ) {
		return new ChunkKey(blockX >> 4, blockZ >> 4);
	}

	public long packed() {
		return (x & 0xFFFFFFFFL) | ((long) z << 32);
	}

	public static ChunkKey unpack(long packed) {
		return new ChunkKey((int) packed, (int) (packed >> 32));
	}
}
