package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefinitionCodecsTest {
	private static final List<String> SLICE_FILES = List.of("town_hall", "house", "wheat_field", "warehouse", "train_station",
		"large_field");
	private static final List<String> ALL_FILES = List.of("town_hall", "town_square", "house", "bunkhouse", "wheat_field",
		"large_field", "warehouse", "train_station", "lumber_camp", "mining_camp", "refinery", "gunpowder_factory", "gunsmith_shop",
		"outpost", "army_camp", "field_camp", "hospital", "supply_depot", "stable", "portal_guard",
		"portal_building", "siege_workshop", "dock", "arsenal", "cannon_post", "star_fort", "star_fort_corner",
		"star_fort_gate", "university", "coal_mine", "steelworks", "power_station", "shipyard", "telegraph_office",
		"laboratory", "vehicle_works", "oil_well", "fuel_works", "bunker", "coast_battery", "radio_mast",
		"aircraft_works", "airfield", "anti_air_post", "electronics_factory",
		"radar_station", "missile_site", "jet_airfield", "helicopter_pad", "balloon_site", "trench_corner",
		"loading_platform");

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
		assertEquals(List.of(new CoinsCost(50), new GoodsCost(Goods.WOOD, 30)), townHall.levels().get(0).cost());
		assertEquals(80, townHall.levels().get(0).effects().buildRadius());
		assertEquals(List.of(new CoinsCost(100), new GoodsCost(Goods.WOOD, 60)), townHall.levels().get(1).cost());
		assertEquals(List.of(new BuildingCountRequirement("civilizations:house", 2)), townHall.levels().get(1).requires());
		assertEquals(96, townHall.levels().get(1).effects().buildRadius());
	}

	@Test
	void goodsCostParses() {
		JsonElement json = JsonParser.parseString("{\"type\":\"civilizations:goods\",\"good\":\"civilizations:wood\",\"amount\":60}");
		assertEquals(new GoodsCost(Goods.WOOD, 60), DefinitionCodecs.COST.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void everyLevelCostsCrownsAndWood() throws IOException {
		for (String name : ALL_FILES) {
			for (LevelDefinition level : decode(name).levels()) {
				List<String> goods = level.cost().stream().map(Cost::good).toList();
				assertEquals(List.of(Goods.COINS, Goods.WOOD), goods.subList(0, 2), level.template());
			}
		}
	}

	@Test
	void theFirstLevelNeverNeedsMetal() throws IOException {
		for (String name : ALL_FILES) {
			assertTrue(decode(name).levels().getFirst().cost().stream().noneMatch(c -> c.good().equals(Goods.METAL)), name);
		}
	}

	@Test
	void aSettlementWithNoWarehouseHasRoomForTheCostOfEachFirstLevel() throws IOException {
		long gathered = SimConfig.defaults().stockpileBaseCapacity() / 2;
		for (String name : ALL_FILES) {
			assertTrue(decode(name).levels().getFirst().cost().stream()
				.filter(c -> c.good().equals(Goods.WOOD)).allMatch(c -> c.amount() <= gathered), name);
		}
	}

	@Test
	void bigBuildingsNeedWoodAndMetalFromLevelThree() throws IOException {
		int[] wood = {100, 200, 400};
		int[] metal = {20, 60, 150};
		for (String name : List.of("town_hall", "warehouse", "train_station")) {
			BuildingDefinition definition = decode(name);
			for (int level = 3; level <= 5; level++) {
				List<Cost> cost = definition.levels().get(level - 1).cost();
				assertEquals(List.of(new GoodsCost(Goods.WOOD, wood[level - 3]), new GoodsCost(Goods.METAL, metal[level - 3])),
					cost.subList(1, cost.size()), name + " level " + level);
			}
		}
	}

	@Test
	void warehouseIsTheOnlyStorageBuildingItNeeds() throws IOException {
		List<LevelDefinition> levels = decode("warehouse").levels();
		assertEquals(List.of(), levels.get(0).requires());
		assertEquals(List.of(), levels.get(1).requires());
		int[] warehouses = {2, 2, 3};
		for (int level = 3; level <= 5; level++) {
			assertEquals(List.of(new BuildingCountRequirement("civilizations:warehouse", warehouses[level - 3])),
				levels.get(level - 1).requires(), "level " + level);
		}
	}

	@Test
	void allSliceDefinitionsDecode() throws IOException {
		for (String name : SLICE_FILES) {
			assertEquals("civilizations:" + name, decode(name).id());
		}
	}

	@Test
	void variantsFollowTheTemplate() {
		JsonElement json = JsonParser.parseString(
			"{\"template\":\"civilizations:house/level_1\",\"variants\":[\"civilizations:house/level_1_b\"]}");
		LevelDefinition level = DefinitionCodecs.LEVEL.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals("civilizations:house/level_1", level.template());
		assertEquals(List.of("civilizations:house/level_1", "civilizations:house/level_1_b"), level.templates());
		JsonElement encoded = DefinitionCodecs.LEVEL.encodeStart(JsonOps.INSTANCE, level).getOrThrow();
		assertEquals(level, DefinitionCodecs.LEVEL.parse(JsonOps.INSTANCE, encoded).getOrThrow());
	}

	@Test
	void levelWithNoVariantsHasOneTemplate() {
		JsonElement json = JsonParser.parseString("{\"template\":\"civilizations:house/level_1\"}");
		assertEquals(List.of("civilizations:house/level_1"),
			DefinitionCodecs.LEVEL.parse(JsonOps.INSTANCE, json).getOrThrow().templates());
	}

	@Test
	void largeFieldFeedsTwentyCitizens() throws IOException {
		BuildingDefinition field = decode("large_field");
		assertEquals(2, field.buffer());
		assertEquals(List.of(new CoinsCost(40), new GoodsCost(Goods.WOOD, 30)), field.levels().getFirst().cost());
		assertEquals(4, field.levels().getFirst().effects().jobSlots());
		assertEquals(20, field.levels().getFirst().effects().foodPerDay() / SimConfig.defaults().foodPerCitizen());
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
