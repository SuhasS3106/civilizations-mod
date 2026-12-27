package io.github.suhass3106.civilizations.sim.military.craft;

public record PilotLimits(double minSpeed, double maxSpeed, double boostSpeed, double acceleration, double pitchRate,
		double rollRate, boolean hasFuel) {
	static final double DIVE = 1.2;
	private static final double JET_RUN = 40;
	private static final double PROPELLER_RUN = 30;
	private static final double JET_PITCH = 75;
	private static final double PROPELLER_PITCH = 60;
	private static final double JET_ROLL = 200;
	private static final double PROPELLER_ROLL = 120;

	public static PilotLimits of(CraftShape shape, double speedFactor, boolean hasFuel) {
		boolean jet = shape.handling().isAJet();
		double factor = hasFuel ? Math.clamp(speedFactor, 0, 1) : 1;
		double slowest = shape.kind() == CraftKind.HOVER ? 0 : shape.take().slowest() * factor;
		double run = jet ? JET_RUN : PROPELLER_RUN;
		double agility = shape.handling().agility();
		return new PilotLimits(slowest, shape.speed() * factor, shape.handling().boostSpeed() * factor,
			slowest * slowest / (2 * run), (jet ? JET_PITCH : PROPELLER_PITCH) * agility,
			(jet ? JET_ROLL : PROPELLER_ROLL) * agility, hasFuel);
	}

	public boolean canBoost() {
		return hasFuel && boostSpeed > 0;
	}

	double diveSpeed() {
		return maxSpeed * DIVE;
	}

	double grip(double speed) {
		if (speed < minSpeed) {
			return speed / minSpeed;
		}
		return speed > maxSpeed ? maxSpeed / speed : 1;
	}
}
