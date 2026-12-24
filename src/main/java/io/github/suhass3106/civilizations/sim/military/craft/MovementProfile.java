package io.github.suhass3106.civilizations.sim.military.craft;

public record MovementProfile(String kind, double minSpeed, double maxSpeed, double acceleration, double turnDegrees,
		double maxSlope, int waterDepth) {
}
