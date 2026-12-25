package io.github.suhass3106.civilizations.sim.military;

import java.util.List;

public record Training(int id, int villageId, String unitId, List<Integer> citizens, int daysLeft) {
	public Training {
		citizens = List.copyOf(citizens);
	}

	public Training with(List<Integer> stillHere, int days) {
		return new Training(id, villageId, unitId, stillHere, days);
	}
}
