package io.github.suhass3106.civilizations.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CraftModelFilesTest {
	private static final Path UNITS_DIR = Path.of("src/main/resources/data/civilizations/civ_unit");
	private static final Path BUILDINGS_DIR = Path.of("src/main/resources/data/civilizations/civ_building");
	private static final Path TEMPLATES_DIR = Path.of("src/main/templates");
	private static final Path ENTITY_TEX_DIR = Path.of("src/main/resources/assets/civilizations/textures/entity");

	@Test
	void eachCraftUnitHasAModel() throws IOException {
		List<String> missing = new ArrayList<>();
		try (Stream<Path> files = Files.list(UNITS_DIR)) {
			for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				if (!obj.has("crew")) {
					continue;
				}
				String unitName = file.getFileName().toString().replace(".json", "");
				String model = obj.has("body") && obj.getAsJsonObject("body").has("model")
					? obj.getAsJsonObject("body").get("model").getAsString() : "";
				if (!model.equals("civilizations:" + unitName)) {
					missing.add(unitName + " (model=" + model + ")");
				}
				Path tex = ENTITY_TEX_DIR.resolve(unitName + ".png");
				if (!Files.exists(tex)) {
					missing.add(unitName + " (missing texture)");
				}
			}
		}
		assertEquals(List.of(), missing, "Craft units missing dedicated model or texture");
	}

	@Test
	void eachLevelHasItsOwnStructure() throws IOException {
		List<String> problems = new ArrayList<>();
		try (Stream<Path> files = Files.list(BUILDINGS_DIR)) {
			for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				JsonObject obj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				JsonArray levels = obj.getAsJsonArray("levels");
				if (levels == null) {
					continue;
				}
				Set<String> seen = new HashSet<>();
				for (JsonElement el : levels) {
					JsonObject lvl = el.getAsJsonObject();
					if (!lvl.has("template")) {
						continue;
					}
					String tmpl = lvl.get("template").getAsString();
					String rel = tmpl.startsWith("civilizations:") ? tmpl.substring("civilizations:".length()) : tmpl;
					if (!Files.exists(TEMPLATES_DIR.resolve(rel + ".txt"))) {
						problems.add(file.getFileName() + " missing " + rel);
					}
					if (!seen.add(tmpl)) {
						problems.add(file.getFileName() + " duplicate " + tmpl);
					}
				}
			}
		}
		assertEquals(List.of(), problems, "Buildings with missing or duplicate level templates");
	}

	@Test
	void itemModelsExistForNewWarItems() {
		Path models = Path.of("src/main/resources/assets/civilizations/models/item");
		for (String item : List.of("assault_rifle", "horn", "field_telephone", "radio", "data_link", "fabric",
				"sniper_rifle", "rocket_launcher")) {
			assertTrue(Files.exists(models.resolve(item + ".json")), "Missing item model: " + item);
		}
	}
}
