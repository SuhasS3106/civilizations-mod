package io.github.suhass3106.civilizations.world;

import net.minecraft.server.level.ServerLevel;

public final class LoadedLand {
	interface ChunkCheck {
		boolean test(int chunkX, int chunkZ);
	}

	private LoadedLand() {
	}

	public static boolean isLoaded(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
		return allChunks(minX, minZ, maxX, maxZ, (x, z) -> level.getChunkSource().getChunkNow(x, z) != null);
	}

	static boolean allChunks(int minX, int minZ, int maxX, int maxZ, ChunkCheck check) {
		for (int x = minX >> 4; x <= maxX >> 4; x++) {
			for (int z = minZ >> 4; z <= maxZ >> 4; z++) {
				if (!check.test(x, z)) {
					return false;
				}
			}
		}
		return true;
	}
}
