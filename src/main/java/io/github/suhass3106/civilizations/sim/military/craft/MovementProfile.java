package io.github.suhass3106.civilizations.sim.military.craft;

public record MovementProfile(String kind, double minSpeed, double maxSpeed, double acceleration, double turnDegrees,
		double maxSlope, int waterDepth) {
	public MovementProfile scaled(double factor) {
		double clamped = Math.clamp(factor, 0, 1);
		return new MovementProfile(kind, minSpeed * clamped, maxSpeed * clamped, acceleration * clamped,
			turnDegrees, maxSlope, waterDepth);
	}
}
