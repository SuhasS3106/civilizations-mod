package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TimeTest {
	@Test
	void aNewDayStartsAfterTheLastTickOfADay() {
		assertEquals(0, Time.day(0));
		assertEquals(0, Time.day(23_999));
		assertEquals(1, Time.day(24_000));
	}
}
