package io.github.suhass3106.civilizations.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TickSlotTest {
	@Test
	void eachServiceRunsOneTimeInEachInterval() {
		for (TickSlot slot : TickSlot.values()) {
			for (int interval : new int[] {10, 20, 100, 200}) {
				assertEquals(3, IntStream.range(0, 3 * interval).filter(tick -> slot.isDue(tick, interval)).count());
			}
		}
	}

	@Test
	void atMostTwoServicesShareATickOfASecond() {
		for (int tick = 0; tick < 20; tick++) {
			int now = tick;
			assertTrue(Arrays.stream(TickSlot.values()).filter(slot -> slot.isDue(now, 20)).count() <= 2, "tick " + tick);
		}
	}
}
