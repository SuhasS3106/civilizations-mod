package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;

public final class Reputation {
	private Reputation() {
	}

	public static void apply(Village village, PlayerRef player, ReputationEvent event) {
		village.reputation.merge(player, event.amount(), Integer::sum);
	}

	public static void decay(Village village, PlayerRef player, long daysSinceContact, SimConfig config) {
		if (daysSinceContact <= config.reputationDecayDays()) {
			return;
		}
		village.reputation.computeIfPresent(player, (p, rep) -> rep - Integer.signum(rep));
	}

	public static boolean eligible(Village village, PlayerRef player, SimConfig config) {
		return village.heroes.contains(player)
			|| village.reputation.getOrDefault(player, 0) >= config.reputationThreshold();
	}
}
