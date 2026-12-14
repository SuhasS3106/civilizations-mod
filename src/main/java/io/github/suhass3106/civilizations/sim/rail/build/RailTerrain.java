package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.Pos;

public interface RailTerrain {
	String blockAt(Pos pos);

	int groundY(int x, int z);

	boolean removable(Pos pos, String block);

	boolean fluid(String block);

	boolean gravity(String block);

	boolean water(int x, int z);
}
