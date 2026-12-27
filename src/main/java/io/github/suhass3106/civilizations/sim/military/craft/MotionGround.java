package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.RailTrack;

public interface MotionGround {
	double height(double x, double z);

	double waterDepth(double x, double z);

	boolean ready(int chunkX, int chunkZ);

	default RailTrack rails() {
		return RailTrack.NONE;
	}
}
