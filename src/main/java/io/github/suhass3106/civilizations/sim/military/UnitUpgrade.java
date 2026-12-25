package io.github.suhass3106.civilizations.sim.military;

import java.util.List;

public record UnitUpgrade(int squadId, String unitId, List<SoldierId> soldiers, long ticksLeft) {
	public UnitUpgrade {
		soldiers = List.copyOf(soldiers);
	}

	public UnitUpgrade after(long ticks) {
		return new UnitUpgrade(squadId, unitId, soldiers, ticksLeft - ticks);
	}
}
