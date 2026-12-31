package io.github.suhass3106.civilizations.rules.bad;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class AsksForAChunk {
	public boolean isLoaded(ServerLevel level, BlockPos place) {
		return level.isLoaded(place);
	}
}
