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
		for (int line = 0; line < LINES; line++) {
			LineBrief brief = land.brief(random, 2);
			String result = switch (LineSurvey.widest(brief, LIMITS, FitResult::length)) {
				case FitOutcome.Fitted fitted -> fitted.fit().work().size() + " tracks";
				case FitOutcome.Unfit unfit -> unfit.reason().split(":")[0];
			};
			results.merge(result, 1, Integer::sum);
		}
		int fitted = results.getOrDefault("2 tracks", 0) + results.getOrDefault("1 tracks", 0);
		int possible = LINES - results.getOrDefault(RouteSearch.NO_ROUTE, 0)
			- results.getOrDefault(Cliffs.IN_FRONT_OF_A_STATION, 0);
		assertTrue(fitted >= possible * (1 - MOST_REFUSED), results.toString());
		assertTrue(possible >= LINES * (1 - 2 * MOST_REFUSED), results.toString());
	}
}
