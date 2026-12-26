package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailVoxelizer;
import java.util.OptionalInt;

public final class RoadCrossings {
	public static final String BAD_HEIGHT = "crosses a road at a bad height";
	public static final double LEVEL = 1;
	public static final double OVER_ROAD = 6;
	public static final double UNDER_ROAD = RailVoxelizer.CLEARANCE + 2;

	private RoadCrossings() {
	}

	public static boolean allowed(double trackY, int roadY) {
		double gap = trackY - roadY;
		return Math.abs(gap) <= LEVEL || gap >= OVER_ROAD || gap <= -UNDER_ROAD;
	}

	static boolean allAllowed(RailSpline spline, TerrainProbe probe) {
		for (double s = 0; s <= spline.length(); s += 1) {
			Vec3d p = spline.sampleAt(s);
			OptionalInt road = probe.roadY((int) Math.floor(p.x()), (int) Math.floor(p.z()));
			if (road.isPresent() && !allowed(p.y(), road.getAsInt())) {
				return false;
			}
		}
		return true;
	}
}
