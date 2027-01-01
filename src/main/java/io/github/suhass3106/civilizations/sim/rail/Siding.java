package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;

public record Siding(int edgeId, int campId, Pos platform, int rotation, int platformId) {
	public static final int NO_PLATFORM = -1;

	public static Siding wanted(int edgeId, int campId, Pos camp) {
		return new Siding(edgeId, campId, camp, 0, NO_PLATFORM);
	}

	public Siding withPlatformAt(Pos origin, int turned) {
		return new Siding(edgeId, campId, origin, turned, platformId);
	}

	public Siding withPlatform(int buildingId) {
		return new Siding(edgeId, campId, platform, rotation, buildingId);
	}
}
