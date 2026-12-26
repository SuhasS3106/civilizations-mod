package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class BuildingSearchTest {
	private static final ViewPart.BuildingRow HOUSE = new ViewPart.BuildingRow(12, "civilizations:house", 2, false,
		0, 0, Optional.empty(), true, Optional.empty());

	@Test
	void anEmptyQueryMatchesEverything() {
		assertTrue(BuildingSearch.matches(HOUSE, "House", "  "));
	}

	@Test
	void theNameMatchesWithoutCase() {
		assertTrue(BuildingSearch.matches(HOUSE, "House", "hou"));
	}

	@Test
	void theDefinitionIdMatches() {
		assertTrue(BuildingSearch.matches(HOUSE, "Maison", "civilizations:ho"));
	}

	@Test
	void theIdMatchesWithOrWithoutAHash() {
		assertTrue(BuildingSearch.matches(HOUSE, "House", "12"));
		assertTrue(BuildingSearch.matches(HOUSE, "House", "#12"));
	}

	@Test
	void aPartOfTheIdDoesNotMatch() {
		assertFalse(BuildingSearch.matches(HOUSE, "House", "#1"));
	}

	@Test
	void anotherNameDoesNotMatch() {
		assertFalse(BuildingSearch.matches(HOUSE, "House", "farm"));
	}
}
