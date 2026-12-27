package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeatKeysTest {
	@Test
	void ctrlAndANumberDoesNotChangeTheHotbar() {
		boolean[] keys = new boolean[9];
		keys[2] = true;
		List<Integer> consumedHotbar = new ArrayList<>();
		int chosen = SeatKeys.pressedSeat(true, keys, consumedHotbar::add);
		assertEquals(2, chosen);
		assertEquals(List.of(2), consumedHotbar);

		List<Integer> untouchedHotbar = new ArrayList<>();
		assertEquals(-1, SeatKeys.pressedSeat(false, keys, untouchedHotbar::add));
		assertTrue(untouchedHotbar.isEmpty());
	}
}
