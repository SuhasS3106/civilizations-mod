package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BlockNamesTest {
	@Test
	void theNumberOfLayersIsInTheText() {
		assertEquals("civilizations:ballast_layer[layers=7]", BlockNames.layers("civilizations:ballast_layer", 7));
		assertEquals("civilizations:ballast_layer", BlockNames.id(BlockNames.layers("civilizations:ballast_layer", 7)));
	}
}
