package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Kingdom;

public sealed interface AnnexResult {
	record Annexed(Kingdom kingdom) implements AnnexResult {
	}

	record Refused(AnnexRefusal reason) implements AnnexResult {
	}
}
