package io.github.suhass3106.civilizations.sim.rail;

public enum EdgeKind {
	MAIN,
	THROAT;

	public boolean carriesTrains(EdgeStatus status) {
		return this != MAIN || status == EdgeStatus.ACTIVE || status == EdgeStatus.ABANDONED;
	}
}
