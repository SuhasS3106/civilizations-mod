package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.Set;

public final class WarScore {
	public static final int BATTLE = 10;
	public static final int SETTLEMENT = 25;
	public static final int CAPITAL = 40;
	public static final int FULL = 100;

	private WarScore() {
	}

	public static int of(War war, int kingdomId) {
		boolean attacks = war.attackers.contains(kingdomId);
		Set<Integer> own = attacks ? war.attackers : war.defenders;
		Set<Integer> enemy = attacks ? war.defenders : war.attackers;
		return Math.clamp(sum(war, own) - sum(war, enemy), 0, FULL);
	}

	private static int sum(War war, Set<Integer> side) {
		return side.stream().mapToInt(id -> war.score.getOrDefault(id, 0)).sum();
	}

	public static void add(CivWorldState state, int winnerId, int loserId, int points) {
		Wars.between(state, winnerId, loserId).ifPresent(war -> war.score.merge(winnerId, points, Integer::sum));
	}
}
