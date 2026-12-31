package io.github.suhass3106.civilizations.sim.reputation;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.SimConfig;
import java.util.Comparator;
import java.util.List;

public final class Reputation {
	public static final int LAND_TAKEN_POINTS = -30;

	private Reputation() {
	}

	public static void apply(Kingdom kingdom, PlayerRef player, int amount, long day) {
		kingdom.reputation.merge(player, amount, Integer::sum);
		kingdom.lastContact.put(player, day);
	}

	public static void decay(Kingdom kingdom, long day, SimConfig config) {
		List<PlayerRef> players = kingdom.reputation.keySet().stream()
			.sorted(Comparator.comparing(PlayerRef::id))
			.toList();
		for (PlayerRef player : players) {
			Long contact = kingdom.lastContact.get(player);
			if (contact == null) {
				kingdom.lastContact.put(player, day);
			} else if (day - contact > config.reputationDecayDays()) {
				int value = kingdom.reputation.get(player);
				int step = config.reputationDecayPerDay();
				int next = value > 0 ? Math.max(0, value - step) : Math.min(0, value + step);
				kingdom.reputation.put(player, next);
			}
		}
	}

	public static boolean eligible(Kingdom kingdom, PlayerRef player, SimConfig config) {
		return kingdom.heroes.contains(player)
			|| kingdom.reputation.getOrDefault(player, 0) >= config.reputationThreshold();
	}
}
