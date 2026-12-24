package io.github.suhass3106.civilizations.sim.military;

import java.util.List;

public record BattleSide(List<Integer> armyIds, List<Integer> reserveSquadIds) {
	public BattleSide {
		armyIds = List.copyOf(armyIds);
		reserveSquadIds = List.copyOf(reserveSquadIds);
	}
}
