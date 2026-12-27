package io.github.suhass3106.civilizations.sim.show;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.show.VoiceBudget.Speaker;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class VoiceBudgetTest {
	private static Speaker<Integer> speaker(int id, String sound, double x) {
		return new Speaker<>(id, sound, x, 0, 0, Math.abs(x), 24);
	}

	@Test
	void onlyTheSixNearestAreHeard() {
		List<Speaker<Integer>> all = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			all.add(speaker(i, "sound " + i, 20 - i));
		}
		assertEquals(List.of(9, 8, 7, 6, 5, 4), VoiceBudget.nearest(all));
	}

	@Test
	void twoEqualSoundsNearEachOtherBecomeOne() {
		assertEquals(List.of(1, 3, 4), VoiceBudget.nearest(List.of(speaker(1, "forge", 2), speaker(2, "forge", 10),
			speaker(3, "saw", 11), speaker(4, "forge", 20))));
	}

	@Test
	void farSoundsAreNotHeard() {
		assertEquals(List.of(), VoiceBudget.nearest(List.of(speaker(1, "forge", 25))));
	}
}
