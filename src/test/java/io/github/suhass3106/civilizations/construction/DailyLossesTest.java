package io.github.suhass3106.civilizations.construction;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class DailyLossesTest {
	private static final UUID ANN = new UUID(0, 1);
	private static final UUID BO = new UUID(0, 2);

	private final DailyLosses losses = new DailyLosses();

	private void reachTheLimit() {
		for (int i = 0; i < DailyLosses.MOST_EACH_DAY; i++) {
			assertTrue(losses.record(ANN, 1, 1, 1));
		}
	}

	@Test
	void theLossStopsAtTheLimitOfTheDay() {
		reachTheLimit();
		assertFalse(losses.record(ANN, 1, 1, 1));
	}

	@Test
	void theNextDayStartsAgain() {
		reachTheLimit();
		assertFalse(losses.record(ANN, 1, 1, 1));
		assertTrue(losses.record(ANN, 1, 2, 1));
	}

	@Test
	void eachPlayerAndEachSettlementHasItsOwnCount() {
		reachTheLimit();
		assertTrue(losses.record(BO, 1, 1, 1));
		assertTrue(losses.record(ANN, 2, 1, 1));
	}

	@Test
	void aNewWorldStartsWithNoLoss() {
		reachTheLimit();
		assertTrue(new DailyLosses().record(ANN, 1, 1, 1));
	}
}
