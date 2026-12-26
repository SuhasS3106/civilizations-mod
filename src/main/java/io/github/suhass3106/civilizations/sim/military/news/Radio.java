package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Radio {
	public static final String MAST = "civilizations:radio_mast";
	public static final double RANGE = 2000;

	private Radio() {
	}

	public static boolean reaches(CivWorldState state, int kingdomId, Vec3d place) {
		return Kingdoms.byId(state, kingdomId).stream().flatMap(kingdom -> kingdom.villageIds.stream())
			.flatMap(id -> Villages.byId(state, id).stream()).flatMap(village -> village.buildings.stream())
			.filter(building -> building.definitionId().equals(MAST))
			.anyMatch(mast -> Math.hypot(mast.origin().x() - place.x(), mast.origin().z() - place.z()) <= RANGE);
	}
}
