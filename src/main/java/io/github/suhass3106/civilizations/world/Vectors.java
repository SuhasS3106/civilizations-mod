package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.world.phys.Vec3;

public final class Vectors {
	private Vectors() {
	}

	public static Vec3d of(Vec3 v) {
		return new Vec3d(v.x, v.y, v.z);
	}

	public static Vec3 of(Vec3d v) {
		return new Vec3(v.x(), v.y(), v.z());
	}
}
