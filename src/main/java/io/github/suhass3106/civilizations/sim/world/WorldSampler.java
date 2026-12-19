package io.github.suhass3106.civilizations.sim.world;

public interface WorldSampler {
	Land land(int x, int z);

	String biome(int x, int z);

	int naturalY(int x, int z);

	int roughY(int x, int z);

	int seaLevel();
}
