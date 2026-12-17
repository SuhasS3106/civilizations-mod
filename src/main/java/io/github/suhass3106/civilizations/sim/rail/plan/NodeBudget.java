package io.github.suhass3106.civilizations.sim.rail.plan;

public final class NodeBudget {
	private long left;

	public NodeBudget(long nodes) {
		this.left = nodes;
	}

	public boolean spend() {
		if (left <= 0) {
			return false;
		}
		left--;
		return true;
	}

	public long left() {
		return left;
	}
}
