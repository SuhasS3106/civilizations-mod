package io.github.suhass3106.civilizations.sim.military.type;

public record Aim(Arc arc, boolean fromTheSides, int bodies, boolean observed, boolean atAircraft, int salvo,
		double seaHits) {
	public static final Aim USUAL = new Aim(Arc.HIGH, false, 0, false, false, 1, 1);

	public enum Arc {
		FLAT,
		HIGH
	}

	public boolean flat() {
		return arc == Arc.FLAT;
	}
}
