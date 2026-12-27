package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.Optional;

public final class Protection {
	private Protection() {
	}

	public static boolean keepsOut(CivWorldState state, PlayerRef player, Pos place) {
		Optional<Kingdom> own = Roles.kingdomOf(state, player);
		return state.villages.stream()
			.filter(village -> Villages.isInside(village, place.x(), place.z(), 0))
			.flatMap(village -> Kingdoms.of(state, village.id).stream())
			.anyMatch(kingdom -> own.isEmpty()
				|| own.get().id != kingdom.id && !Wars.atWar(state, own.get().id, kingdom.id));
	}
}
