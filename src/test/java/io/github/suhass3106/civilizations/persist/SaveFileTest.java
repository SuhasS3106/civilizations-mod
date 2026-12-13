package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.world.CivSavedData;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SaveFileTest {
	@Test
	void saveFileIsInTheNamespaceFolder() {
		Path folder = Path.of("world", "data");
		assertEquals(folder.resolve("civilizations").resolve("state.dat"), CivSavedData.saveFile(folder));
	}
}
