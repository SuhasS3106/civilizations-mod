package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;

public interface WorldSampler {
	Land land(int x, int z);

	default Land land(ChunkKey chunk) {
		return land(chunk.centreBlockX(), chunk.centreBlockZ());
	}

	String biome(int x, int z);

	int naturalY(int x, int z);

	int roughY(int x, int z);

	int seaLevel();
}
