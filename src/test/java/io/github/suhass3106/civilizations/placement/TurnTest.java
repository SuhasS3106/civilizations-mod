package io.github.suhass3106.civilizations.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TurnTest {
	@Test
	void clockwiseFromThreeIsZero() {
		assertEquals(0, Turn.apply(3, false));
	}

	@Test
	void counterClockwiseFromZeroIsThree() {
		assertEquals(3, Turn.apply(0, true));
	}

	@Test
	void fourTurnsReturnToStart() {
		int rotation = 2;
		for (int i = 0; i < 4; i++) {
			rotation = Turn.apply(rotation, true);
		}
		assertEquals(2, rotation);
	}
}
