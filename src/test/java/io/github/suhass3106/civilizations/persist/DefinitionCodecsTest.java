package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefinitionCodecsTest {
	private static final List<String> SLICE_FILES = List.of("town_hall", "house", "wheat_field", "storehouse", "warehouse", "train_station");

	private static JsonElement resource(String name) throws IOException {
		try (InputStream stream = DefinitionCodecsTest.class.getResourceAsStream("/data/civilizations/civ_building/" + name + ".json")) {
			assertTrue(stream != null, "resource exists: " + name);
			try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(reader);
			}
		}
	}

	private static BuildingDefinition decode(String name) throws IOException {
		return DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE, resource(name)).getOrThrow();
	}

	@Test
	void townHallJsonMatchesSpec() throws IOException {
		BuildingDefinition townHall = decode("town_hall");
		assertEquals("civilizations:town_hall", townHall.id());
		assertEquals("civic", townHall.category());
		assertEquals(3, townHall.buffer());
		assertEquals(5, townHall.levels().size());
		assertEquals(List.of(new CoinsCost(60)), townHall.levels().get(0).cost());
		assertEquals(80, townHall.levels().get(0).effects().buildRadius());
		assertEquals(List.of(new CoinsCost(120)), townHall.levels().get(1).cost());
		assertEquals(List.of(new BuildingCountRequirement("civilizations:house", 2)), townHall.levels().get(1).requires());
		assertEquals(96, townHall.levels().get(1).effects().buildRadius());
	}

	@Test
	void allSliceDefinitionsDecode() throws IOException {
		for (String name : SLICE_FILES) {
			assertEquals("civilizations:" + name, decode(name).id());
		}
	}

	@Test
	void unknownCostTypeFails() {
		JsonElement json = JsonParser.parseString("{\"type\":\"civilizations:gold\",\"amount\":1}");
		assertTrue(DefinitionCodecs.COST.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void negativeCoinAmountFails() {
		JsonElement json = JsonParser.parseString("{\"type\":\"civilizations:coins\",\"amount\":-1}");
		assertTrue(DefinitionCodecs.COST.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void negativeMinIsRejected() {
		JsonElement json = JsonParser.parseString("{\"type\":\"civilizations:building_count\",\"building\":\"civilizations:house\",\"min\":-1}");
		assertTrue(DefinitionCodecs.REQUIREMENT.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void negativeBufferIsRejected() {
		JsonElement json = JsonParser.parseString(
			"{\"id\":\"civilizations:x\",\"category\":\"c\",\"buffer\":-1,\"levels\":[{\"template\":\"civilizations:x\"}]}");
		assertTrue(DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void unknownTypeKeyIsRejected() {
		JsonElement json = JsonParser.parseString("{\"type\":\"civilizations:gold\",\"building\":\"x\",\"min\":1}");
		assertTrue(DefinitionCodecs.REQUIREMENT.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void emptyLevelListFails() {
		JsonElement json = JsonParser.parseString("{\"id\":\"civilizations:x\",\"category\":\"c\",\"levels\":[]}");
		assertTrue(DefinitionCodecs.BUILDING.parse(JsonOps.INSTANCE, json).error().isPresent());
	}

	@Test
	void costRoundTrips() {
		Cost cost = new CoinsCost(75);
		JsonElement json = DefinitionCodecs.COST.encodeStart(JsonOps.INSTANCE, cost).getOrThrow();
		DataResult<Cost> decoded = DefinitionCodecs.COST.parse(JsonOps.INSTANCE, json);
		assertEquals(cost, decoded.getOrThrow());
	}

	@Test
	void requirementRoundTrips() {
		BuildingCountRequirement requirement = new BuildingCountRequirement("civilizations:house", 3);
		JsonElement json = DefinitionCodecs.REQUIREMENT.encodeStart(JsonOps.INSTANCE, requirement).getOrThrow();
		assertEquals(requirement, DefinitionCodecs.REQUIREMENT.parse(JsonOps.INSTANCE, json).getOrThrow());
	}
}
