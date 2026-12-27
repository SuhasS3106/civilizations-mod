package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import org.joml.Quaternionf;

public final class CraftRotation {
	private CraftRotation() {
	}

	public static Quaternionf of(CraftMotion motion) {
		return of(motion.yaw(), motion.pitch(), motion.roll());
	}

	public static Quaternionf of(Attitude attitude) {
		return of(attitude.yaw(), attitude.pitch(), attitude.roll());
	}

	private static Quaternionf of(double yaw, double pitch, double roll) {
		return new Quaternionf().rotationYXZ((float) Math.toRadians(180 - yaw), (float) Math.toRadians(-pitch),
			(float) Math.toRadians(-roll));
	}
}
