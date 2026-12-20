package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;

public sealed interface KingOrder {
	record SetTax(int villageId, double rate) implements KingOrder {
	}

	record PlantFlag(int sourceVillageId, Pos pos) implements KingOrder {
	}
}
