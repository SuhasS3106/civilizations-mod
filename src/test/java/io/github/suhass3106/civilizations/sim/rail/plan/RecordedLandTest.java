package io.github.suhass3106.civilizations.sim.rail.plan;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class RecordedLandTest {
	private static final int LINES = 60;
	private static final double MOST_REFUSED = 0.1;
	private static final SearchLimits LIMITS = new SearchLimits(200000, 4096);

	@Test
	void mostLinesFitOnRealLand() throws IOException {
		RecordedLand land = RecordedLand.read();
		Random random = new Random(1);
		Map<String, Integer> results = new TreeMap<>();
		int possible = LINES;
		int refused = 0;
		for (int line = 0; line < LINES; line++) {
			LineBrief brief = land.brief(random, 2);
			switch (LineSurvey.widest(brief, LIMITS, FitResult::length)) {
				case FitOutcome.Fitted fitted -> results.merge(fitted.fit().work().size() + " tracks", 1, Integer::sum);
				case FitOutcome.Unfit unfit -> {
					possible -= unfit.isForcedByTheLand() ? 1 : 0;
					refused += unfit.isForcedByTheLand() ? 0 : 1;
					results.merge(unfit.reason().split(":")[0], 1, Integer::sum);
				}
			}
		}
		assertTrue(refused <= possible * MOST_REFUSED, results.toString());
		assertTrue(possible >= LINES * (1 - 2 * MOST_REFUSED), results.toString());
	}
}
