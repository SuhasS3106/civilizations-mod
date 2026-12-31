package io.github.suhass3106.civilizations.sim.rail;

public record DirectedEdge(int edgeId, boolean reversed, int lane) {
	public DirectedEdge onLane(int other) {
		return new DirectedEdge(edgeId, reversed, other);
	}
}
