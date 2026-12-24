package io.github.suhass3106.civilizations.sim.military.battle.arena;

import java.util.List;

public record ArenaResult(int winnerSide, int ticks, List<Fate> fates) {
	public static final int NOBODY = -1;

	public record Fate(int side, double healthPart, double x, double z, double damage, int hits, int hitsOnFriends,
			int shots, int idleTicks, int backTicks) {
	}

	public ArenaResult {
		fates = List.copyOf(fates);
	}

	public long living(int side) {
		return fates.stream().filter(fate -> fate.side() == side && fate.healthPart() > 0).count();
	}
}
