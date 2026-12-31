package io.github.suhass3106.civilizations.sim.rail.build;

public record Column(int x, int z, double s, double outside, double trackY, ColumnCase kind) {
	public boolean isInTheBed() {
		return outside <= 0;
	}
}
