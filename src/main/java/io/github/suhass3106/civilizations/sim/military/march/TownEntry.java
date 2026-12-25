package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

final class TownEntry {
	private TownEntry() {
	}

	static boolean isShut(CivWorldState state, Army army, Vec3d now, Vec3d next) {
		return state.villages.stream()
			.filter(village -> isInside(village, next) && !isInside(village, now))
			.filter(village -> Gates.keepOut(state, village.id, army.kingdomId))
			.anyMatch(village -> Kingdoms.of(state, village.id)
				.filter(owner -> Wars.atWar(state, owner.id, army.kingdomId)).isPresent());
	}

	private static boolean isInside(Village village, Vec3d place) {
		return Math.hypot(village.centre.x() - place.x(), village.centre.z() - place.z()) <= village.buildRadius;
	}
}
