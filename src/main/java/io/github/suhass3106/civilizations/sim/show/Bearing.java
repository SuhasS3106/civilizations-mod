package io.github.suhass3106.civilizations.sim.show;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Bearing {
	private static final int FULL_TURN = 360;
	private static final int STEP = 5;

	private Bearing() {
	}

	static Vec3d middle(Building building) {
		double x = building.footprint().stream().mapToInt(Pos::x).average().orElse(building.origin().x());
		double z = building.footprint().stream().mapToInt(Pos::z).average().orElse(building.origin().z());
		return new Vec3d(x + 0.5, building.origin().y(), z + 0.5);
	}

	static int pose(Building building, Vec3d place, int contacts) {
		Vec3d way = place.subtract(middle(building));
		double degrees = Math.toDegrees(Math.atan2(-way.x(), way.z()));
		int stepped = Math.floorMod((int) Math.round(degrees / STEP) * STEP, FULL_TURN);
		return contacts * FULL_TURN + stepped;
	}

	public static int degrees(int pose) {
		return Math.floorMod(pose, FULL_TURN);
	}

	public static int contacts(int pose) {
		return Math.max(0, pose) / FULL_TURN;
	}
}
