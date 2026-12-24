package io.github.suhass3106.civilizations.sim.military.craft;

public record CraftControl(double power, double turn, double noseYaw, double nosePitch, boolean brake) {
	public CraftControl {
		power = Math.clamp(power, -1.0, 1.0);
		turn = Math.clamp(turn, -1.0, 1.0);
	}

	public static CraftControl idle(CraftMotion motion) {
		return new CraftControl(0, 0, motion.yaw(), 0, false);
	}
}
