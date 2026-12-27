package io.github.suhass3106.civilizations.sim.military.craft;

public final class Suspension {
	private static final double LEAN_PER_TICK = 0.5;
	private static final double KICK = 0.15;
	private static final double KICK_GOES = 0.75;
	private static final double AT_REST = 0.001;

	public record View(float pitch, float back) {
		public static final View STILL = new View(0, 0);
	}

	private View before = View.STILL;
	private View now = View.STILL;
	private double speed;

	public void fire() {
		now = new View(now.pitch(), (float) KICK);
	}

	public void tick(double nextSpeed, MovementProfile profile, double mostLean) {
		double change = Math.abs(nextSpeed) - Math.abs(speed);
		double usual = change > 0 ? profile.acceleration() : profile.braking();
		double share = usual > 0 ? Math.clamp(change / usual, -1, 1) * Math.signum(nextSpeed + speed) : 0;
		double back = now.back() * KICK_GOES;
		speed = nextSpeed;
		before = now;
		now = new View((float) Heading.approach(now.pitch(), -share * mostLean, LEAN_PER_TICK),
			(float) (back < AT_REST ? 0 : back));
	}

	public View view(float partialTick) {
		return new View(before.pitch() + (now.pitch() - before.pitch()) * partialTick,
			before.back() + (now.back() - before.back()) * partialTick);
	}
}
