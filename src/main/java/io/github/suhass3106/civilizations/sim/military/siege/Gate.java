package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Pos;

public record Gate(int id, int villageId, Pos corner, boolean alongX, int width, int height, boolean open,
		double lost) {
	public static final int LARGEST_SIDE = 9;
	public static final double HEALTH_FOR_A_BLOCK = 20;

	public double full() {
		return width * height * HEALTH_FOR_A_BLOCK;
	}

	public boolean broken() {
		return lost >= full();
	}

	Gate withOpen(boolean newOpen) {
		return new Gate(id, villageId, corner, alongX, width, height, newOpen, lost);
	}

	Gate withLost(double newLost) {
		return new Gate(id, villageId, corner, alongX, width, height, open, Math.clamp(newLost, 0, full()));
	}
}
