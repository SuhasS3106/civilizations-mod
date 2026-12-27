package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Battle;
import java.util.Optional;

public final class KnownAttacks {
	private KnownAttacks() {
	}

	public static Optional<Village> on(CivWorldState state, PlayerRef player) {
		return state.kingdoms.stream()
			.filter(kingdom -> Members.isMember(state, kingdom.id, player))
			.flatMap(kingdom -> state.military.battles.stream()
				.filter(battle -> battle.knownTo.contains(kingdom.id))
				.flatMap(battle -> village(state, kingdom, battle).stream()))
			.findFirst();
	}

	private static Optional<Village> village(CivWorldState state, Kingdom kingdom, Battle battle) {
		return Messages.villageAt(state, kingdom, battle.place);
	}
}
