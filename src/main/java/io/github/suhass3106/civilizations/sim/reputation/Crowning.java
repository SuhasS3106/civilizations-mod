package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;

public final class Crowning {
	private Crowning() {
	}

	public static boolean grantHero(CivWorldState state, Kingdom kingdom, PlayerRef player, KingdomSettings settings,
			long day) {
		if (Kingdoms.ruledBy(state, player).isPresent()) {
			if (kingdom.rulers.contains(player)) {
				return false;
			}
			Reputation.apply(kingdom, player, settings.raidReputation(), day);
			return true;
		}
		return kingdom.heroes.add(player);
	}

	public static void crown(CivWorldState state, Kingdom kingdom, PlayerRef player, SimConfig config) {
		if (kingdom.playerRuled()) {
			throw new IllegalStateException("a player already rules " + kingdom.name);
		}
		if (Kingdoms.ruledBy(state, player).isPresent()) {
			throw new IllegalStateException("player already rules a kingdom");
		}
		if (!Reputation.eligible(kingdom, player, config)) {
			throw new IllegalStateException("player is not eligible for the crown of " + kingdom.name);
		}
		kingdom.rulers.add(player);
		kingdom.crownedDay = state.lastTick / Simulation.DAY_TICKS;
		kingdom.npcKingId = null;
		Villages.byId(state, kingdom.capitalId).ifPresent(v -> v.treasury.deposit(config.coronationGrant()));
	}
}
