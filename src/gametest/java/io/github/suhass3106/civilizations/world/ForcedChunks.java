package io.github.suhass3106.civilizations.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public final class ForcedChunks {
	private static final Map<Long, Integer> COUNTS = new HashMap<>();

	private ForcedChunks() {
	}

	public static void force(ServerLevel level, int chunkX, int chunkZ) {
		COUNTS.merge(ChunkPos.pack(chunkX, chunkZ), 1, Integer::sum);
		level.setChunkForced(chunkX, chunkZ, true);
	}

	public static void release(ServerLevel level, int chunkX, int chunkZ) {
		long key = ChunkPos.pack(chunkX, chunkZ);
		int count = COUNTS.merge(key, -1, Integer::sum);
		if (count <= 0) {
			COUNTS.remove(key);
			level.setChunkForced(chunkX, chunkZ, false);
		}
	}
}
