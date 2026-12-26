package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

public record Drop(int armyId, List<Integer> squads, List<Vec3d> places) {
	public static final Drop NONE = new Drop(0, List.of(), List.of());

	public Drop {
		squads = List.copyOf(squads);
		places = List.copyOf(places);
	}
}
