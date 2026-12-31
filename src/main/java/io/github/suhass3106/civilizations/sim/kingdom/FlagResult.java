package io.github.suhass3106.civilizations.sim.kingdom;

public sealed interface FlagResult permits FlagResult.Planted, FlagResult.Refused {
	record Planted(int villageId) implements FlagResult {
	}

	record Refused(FlagRefusal reason) implements FlagResult {
	}
}
