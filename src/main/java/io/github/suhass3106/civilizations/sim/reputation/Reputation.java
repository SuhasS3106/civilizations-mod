package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Comparator;
import java.util.List;

public final class Reputation {
	private Reputation() {
	}

	public static void apply(Village village, PlayerRef player, int amount, long day) {
		village.reputation.merge(player, amount, Integer::sum);
		village.lastContact.put(player, day);
	}

	public static void decay(Village village, long day, SimConfig config) {
		List<PlayerRef> players = village.reputation.keySet().stream()
			.sorted(Comparator.comparing(PlayerRef::id))
			.toList();
		for (PlayerRef player : players) {
			Long contact = village.lastContact.get(player);
			if (contact == null) {
				village.lastContact.put(player, day);
			} else if (day - contact > config.reputationDecayDays()) {
				int value = village.reputation.get(player);
				int step = config.reputationDecayPerDay();
				int next = value > 0 ? Math.max(0, value - step) : Math.min(0, value + step);
				village.reputation.put(player, next);
			}
		}
	}

	public static boolean eligible(Village village, PlayerRef player, SimConfig config) {
		return village.heroes.contains(player)
			|| village.reputation.getOrDefault(player, 0) >= config.reputationThreshold();
	}
}
