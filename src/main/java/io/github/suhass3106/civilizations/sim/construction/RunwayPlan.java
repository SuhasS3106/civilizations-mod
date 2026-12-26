package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public record RunwayPlan(Vec3d start, Vec3d end, List<Vec3d> places, boolean rope) {
	public RunwayPlan {
		places = List.copyOf(places);
	}

	public RunwayPlan(Vec3d start, Vec3d end, List<Vec3d> places) {
		this(start, end, places, false);
	}
}
