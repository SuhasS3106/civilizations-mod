package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.Pos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class LoadedLand {
	interface ChunkCheck {
		boolean test(int chunkX, int chunkZ);
	}

	private LoadedLand() {
	}

	public static boolean isLoaded(ServerLevel level, Pos place) {
		return isLoaded(level, place.x(), place.z());
	}

	public static boolean isLoaded(ServerLevel level, BlockPos place) {
		return isLoaded(level, place.getX(), place.getZ());
	}

	public static boolean isLoaded(ServerLevel level, int x, int z) {
		return isChunkLoaded(level, x >> 4, z >> 4);
	}

	public static boolean isLoaded(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
		return allChunks(minX, minZ, maxX, maxZ, (x, z) -> isChunkLoaded(level, x, z));
	}

	public static boolean isChunkLoaded(ServerLevel level, int chunkX, int chunkZ) {
		return level.getChunkSource().getChunkNow(chunkX, chunkZ) != null;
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
