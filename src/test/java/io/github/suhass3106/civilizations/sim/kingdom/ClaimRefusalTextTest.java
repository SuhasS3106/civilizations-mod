package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ClaimRefusalTextTest {
	private static final Path LANG = Path.of("src/main/resources/assets/civilizations/lang/en_us.json");

	@Test
	void refusalIsShownInWords() throws IOException {
		String lang = Files.readString(LANG);
		for (ClaimRefusal refusal : ClaimRefusal.values()) {
			assertTrue(lang.contains("\"" + refusal.textKey() + "\""), "missing lang key for " + refusal);
		}
	}
}
