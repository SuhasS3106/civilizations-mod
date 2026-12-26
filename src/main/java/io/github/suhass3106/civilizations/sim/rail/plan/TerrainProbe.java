package io.github.suhass3106.civilizations.sim.rail.plan;

import java.util.OptionalInt;

public interface TerrainProbe {
	int groundY(int x, int z);

	boolean ocean(int x, int z);

	boolean river(int x, int z);

	default OptionalInt roadY(int x, int z) {
		return OptionalInt.empty();
	}
}
