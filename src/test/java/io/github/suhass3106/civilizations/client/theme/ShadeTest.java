package io.github.suhass3106.civilizations.client.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShadeTest {
	@Test
	void mixAtZeroKeepsTheBase() {
		assertEquals(0xFF102030, Shade.mix(0xFF102030, 0xFFFFFFFF, 0f));
	}

	@Test
	void mixAtOneGivesTheOther() {
		assertEquals(0xFFFFFFFF, Shade.mix(0xFF102030, 0xFFFFFFFF, 1f));
	}

	@Test
	void mixKeepsTheBaseAlpha() {
		assertEquals(0x80000000, Shade.mix(0x80000000, 0xFF000000, 0.5f) & 0xFF000000);
	}

	@Test
	void lightenMovesTowardWhite() {
		assertEquals(0xFF808080, Shade.lighten(0xFF000000, 0.5f));
	}

	@Test
	void darkenMovesTowardBlack() {
		assertEquals(0xFF404040, Shade.darken(0xFF808080, 0.5f));
	}
}
