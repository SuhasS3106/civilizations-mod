package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.military.SoldierId;
import java.util.List;

public record BattleReport(int winnerSide, List<SoldierId> dead, List<SoldierId> missing, int steps, String reason) {
	public static final int NOBODY = -1;
	public static final String FIGHTING = "fighting";
	public static final String PAUSED = "paused";
	public static final String BEATEN = "beaten";
	public static final String BOTH_BEATEN = "both_beaten";
	public static final String STALEMATE = "stalemate";

	public BattleReport {
		dead = List.copyOf(dead);
		missing = List.copyOf(missing);
	}

	public boolean over() {
		return reason.equals(BEATEN) || reason.equals(BOTH_BEATEN) || reason.equals(STALEMATE);
	}
}
