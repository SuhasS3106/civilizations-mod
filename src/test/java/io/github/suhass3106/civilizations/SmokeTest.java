package io.github.suhass3106.civilizations;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SmokeTest {
	@Test
	void modIdIsCivilizations() {
		assertEquals("civilizations", CivilizationsMod.MOD_ID);
	}
}
