package io.github.suhass3106.civilizations.sim.construction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.DefinitionCodecs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BuildingStrengthTest {
	private static final Path BUILDINGS = Path.of("src/main/resources/data/civilizations/civ_building");

	private static BuildingDefinition building(String name) throws IOException {
		return DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE,
			JsonParser.parseString(Files.readString(BUILDINGS.resolve(name + ".json")))).getOrThrow();
	}

	@Test
	void eachBuildingHasItsStrength() throws IOException {
		Map<String, Double> expected = Map.of("house", 1.0, "wheat_field", 1.0, "town_hall", 1.0, "steelworks", 1.5,
			"train_station", 1.5, "coal_mine", 1.5, "star_fort_gate", 4.0, "trench", 4.0, "bunker", 6.0,
			"coast_battery", 6.0);
		for (Map.Entry<String, Double> entry : expected.entrySet()) {
			assertEquals(entry.getValue(), building(entry.getKey()).strength(1), entry.getKey());
		}
	}

	@Test
	void researchDoesNotChangeTheStrength() throws IOException {
		assertEquals(6, building("bunker").withTopics(Set.of("bunkers")).strength(1));
	}
}
