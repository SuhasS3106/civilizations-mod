package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.reputation.Standing;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CrownPathTest {
	@Test
	void aNewPlayerEarnsTheWholeThreshold() {
		CrownPath path = CrownPath.of(true, 0, 100, false);
		assertEquals(CrownPath.Step.EARN, path.step());
		assertEquals(100, path.missing());
		assertEquals(0, path.percent());
	}

	@Test
	void reputationFillsTheBar() {
		CrownPath path = CrownPath.of(true, 60, 150, false);
		assertEquals(90, path.missing());
		assertEquals(40, path.percent());
	}

	@Test
	void badReputationMustBeRepairedFirst() {
		CrownPath path = CrownPath.of(true, -45, 100, false);
		assertEquals(CrownPath.Step.REPAIR, path.step());
		assertEquals(45, path.missing());
		assertEquals(45, path.percent());
	}

	@Test
	void anEligiblePlayerIsReadyAndTheBarIsFull() {
		CrownPath hero = CrownPath.of(true, 10, 100, true);
		assertEquals(CrownPath.Step.READY, hero.step());
		assertEquals(100, hero.percent());
	}

	@Test
	void theWildernessHasNoCrown() {
		assertEquals(CrownPath.Step.NO_KINGDOM, CrownPath.of(false, 0, 100, false).step());
	}

	@Test
	void eachStepAndStandingHasText() throws IOException {
		String lang = Files.readString(Path.of("src/main/resources/assets/civilizations/lang/en_us.json"));
		for (CrownPath.Step step : CrownPath.Step.values()) {
			assertTrue(lang.contains("\"" + step.textKey() + "\""), step.textKey());
		}
		for (Standing standing : Standing.values()) {
			assertTrue(lang.contains("\"civilizations.precrown.standing." + standing.name().toLowerCase() + "\""),
				standing.name());
		}
	}
}
