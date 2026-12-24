package io.github.suhass3106.civilizations.sim.military.craft;

public final class MoveAllowance {
	private static final double MILLISECONDS_PER_MOVE = 50;
	private static final double MOST = 20;

	private double moves = MOST;
	private long updatedAt;

	public MoveAllowance(long now) {
		this.updatedAt = now;
	}

	public boolean take(long now) {
		moves = Math.min(MOST, moves + Math.max(0, now - updatedAt) / MILLISECONDS_PER_MOVE);
		updatedAt = now;
		if (moves < 1) {
			return false;
		}
		moves--;
		return true;
	}
}
