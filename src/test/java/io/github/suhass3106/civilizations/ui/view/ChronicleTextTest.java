package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ChronicleTextTest {
	@Test
	void replacesIds() {
		assertEquals("House finished", ChronicleText.format("civilizations:house finished", id -> "House"));
	}
}
