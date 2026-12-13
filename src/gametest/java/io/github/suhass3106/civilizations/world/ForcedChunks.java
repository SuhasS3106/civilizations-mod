package io.github.suhass3106.civilizations.world;

import net.minecraft.server.level.ServerLevel;

public final class ForcedChunks {
	private ForcedChunks() {
	}

	public static void force(ServerLevel level, int chunkX, int chunkZ) {
		level.setChunkForced(chunkX, chunkZ, true);
	}
}
