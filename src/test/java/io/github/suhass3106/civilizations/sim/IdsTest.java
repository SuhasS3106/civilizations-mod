package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IdsTest {
	@Test
	void thePathHasNoNamespace() {
		assertEquals("wheat", Ids.path("minecraft:wheat"));
		assertEquals("wheat", Ids.path("wheat"));
	}

	@Test
	void theFolderHasNoLevel() {
		assertEquals("train_station", Ids.folder("train_station/level_5"));
		assertEquals("gate", Ids.folder("gate"));
	}
}
