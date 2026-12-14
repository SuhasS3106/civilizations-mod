package io.github.suhass3106.civilizations.sim.rail.train;

public enum CarKind {
	LOCOMOTIVE(11.3, 4.0),
	WAGON(6.0, 2.1),
	COACH(8.0, 2.8);

	public static final double HALF_WIDTH = 1.0625;

	private final double length;
	private final double halfWheelbase;

	CarKind(double length, double halfWheelbase) {
		this.length = length;
		this.halfWheelbase = halfWheelbase;
	}

	public double length() {
		return length;
	}

	public double halfWheelbase() {
		return halfWheelbase;
	}
}
