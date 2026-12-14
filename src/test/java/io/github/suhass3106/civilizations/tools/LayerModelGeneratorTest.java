package io.github.suhass3106.civilizations.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LayerModelGeneratorTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/civilizations");

	@Test
	void generatedFilesMatch() throws IOException {
		for (Map.Entry<Path, String> file : LayerModelGenerator.files().entrySet()) {
			assertEquals(file.getValue(), Files.readString(ASSETS.resolve(file.getKey())), file.getKey().toString());
		}
	}

	@Test
	void fiftyOneFiles() {
		assertEquals(51, LayerModelGenerator.files().size());
	}

	@Test
	void halfLayerIsEightHigh() {
		String model = LayerModelGenerator.files().get(Path.of("models/block/ballast_layer_8.json"));
		assertTrue(model.contains("[16, 8, 16]"));
		assertTrue(model.contains("[0, 8, 16, 16]"));
		assertFalse(model.contains("\"cullface\": \"north\""));
	}

	@Test
	void fullLayerCullsItsSides() {
		String model = LayerModelGenerator.files().get(Path.of("models/block/stone_brick_layer_16.json"));
		assertTrue(model.contains("\"cullface\": \"north\""));
		assertTrue(model.contains("\"cullface\": \"up\""));
	}

	@Test
	void onlyTheGrassTopIsTinted() {
		Map<Path, String> files = LayerModelGenerator.files();
		assertTrue(files.get(Path.of("models/block/grass_layer_3.json")).contains("\"tintindex\": 0"));
		assertFalse(files.get(Path.of("models/block/ballast_layer_3.json")).contains("tintindex"));
	}
}
