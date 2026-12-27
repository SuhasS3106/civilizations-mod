package io.github.suhass3106.civilizations.sim.military.craft;

public record MovementProfile(String kind, double minSpeed, double maxSpeed, double acceleration, double turnDegrees,
		double maxSlope, int waterDepth, double braking) {
	private static final double USUAL_BRAKES = 4;

	public MovementProfile(String kind, double minSpeed, double maxSpeed, double acceleration, double turnDegrees,
			double maxSlope, int waterDepth) {
		this(kind, minSpeed, maxSpeed, acceleration, turnDegrees, maxSlope, waterDepth, USUAL_BRAKES * acceleration);
	}

	static MovementProfile onLand(String kind, double speed, double turnDegrees, Weight weight) {
		return new MovementProfile(kind, 0, speed, weight.acceleration(speed), turnDegrees, 1, 0, weight.braking(speed));
	}

	public MovementProfile scaled(double factor) {
		double clamped = Math.clamp(factor, 0, 1);
		return new MovementProfile(kind, minSpeed * clamped, maxSpeed * clamped, acceleration * clamped,
			turnDegrees, maxSlope, waterDepth, braking);
	}

	double wayToStop(double speed) {
		return braking > 0 ? speed * speed / (2 * braking) : 0;
	}
}
