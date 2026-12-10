package io.github.suhass3106.civilizations.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LegacyScanRulesTest {
	@Test
	void housesBecomeHouses() {
		assertEquals(Optional.of("civilizations:house"),
			LegacyScan.classify("minecraft:village/plains/houses/plains_small_house_1"));
	}

	@Test
	void farmsBecomeWheatFields() {
		assertEquals(Optional.of("civilizations:wheat_field"),
			LegacyScan.classify("minecraft:village/plains/houses/plains_large_farm_1"));
	}

	@Test
	void streetsAndTownCentresAreIgnored() {
		assertEquals(Optional.empty(), LegacyScan.classify("minecraft:village/plains/streets/corner_01"));
		assertEquals(Optional.empty(), LegacyScan.classify("minecraft:village/plains/town_centers/plains_meeting_point_1"));
	}
}
