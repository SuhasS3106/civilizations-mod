package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BuildingDefinitionTest {
	private static LevelDefinition level(String template) {
		return new LevelDefinition(template, List.of(), List.of(), Effects.NONE);
	}

	private static final BuildingDefinition TWO_LEVELS = new BuildingDefinition("civilizations:house", "housing",
		List.of(level("one"), level("two")), 1);

	@Test
	void levelWithinRangeIsFound() {
		assertEquals("one", TWO_LEVELS.level(1).orElseThrow().template());
		assertEquals("two", TWO_LEVELS.level(2).orElseThrow().template());
	}

	@Test
	void levelAboveTheRangeIsEmpty() {
		assertTrue(TWO_LEVELS.level(3).isEmpty());
	}

	@Test
	void levelBelowOneIsEmpty() {
		assertTrue(TWO_LEVELS.level(0).isEmpty());
		assertTrue(TWO_LEVELS.level(-1).isEmpty());
	}
}
