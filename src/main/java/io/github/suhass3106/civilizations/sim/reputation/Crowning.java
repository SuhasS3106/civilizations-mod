package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Optional;

public final class Crowning {
	private Crowning() {
	}

	public static void crown(CivWorldState state, Kingdom kingdom, PlayerRef player, SimConfig config) {
		if (kingdom.playerRuled()) {
			throw new IllegalStateException("a player already rules " + kingdom.name);
		}
		if (Kingdoms.ruledBy(state, player).isPresent()) {
			throw new IllegalStateException("player already rules a kingdom");
		}
		boolean eligible = kingdom.villageIds.stream()
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.anyMatch(v -> Reputation.eligible(v, player, config));
		if (!eligible) {
			throw new IllegalStateException("player is not eligible for the crown of " + kingdom.name);
		}
		kingdom.rulers.add(player);
		kingdom.npcKingId = null;
		Villages.byId(state, kingdom.capitalId).ifPresent(v -> v.treasury.deposit(config.coronationGrant()));
	}
}
