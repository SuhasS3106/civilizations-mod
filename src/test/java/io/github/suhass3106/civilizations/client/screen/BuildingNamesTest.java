package io.github.suhass3106.civilizations.client.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BuildingNamesTest {
	@Test
	void namespaceIsDropped() {
		assertEquals("Bunkhouse", BuildingNames.readable("civilizations:bunkhouse"));
	}

	@Test
	void underscoresBecomeSpacesInSentenceCase() {
		assertEquals("Lumber camp", BuildingNames.readable("lumber_camp"));
	}

	@Test
	void shortIdKeepsTheLastPart() {
		assertEquals("mining_camp", BuildingNames.shortId("civilizations:mining_camp"));
	}

	@Test
	void keyUsesTheShortId() {
		assertEquals("civilizations.building.refinery", BuildingNames.key("civilizations:refinery"));
	}
}
