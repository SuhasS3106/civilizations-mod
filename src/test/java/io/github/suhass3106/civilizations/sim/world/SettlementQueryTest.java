package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SettlementQueryTest {
	@Test
	void parsesStructurePaths() {
		assertEquals(Optional.of(new SettlementQuery(false, null)), SettlementQuery.parse("village"));
		assertEquals(Optional.of(new SettlementQuery(true, null)), SettlementQuery.parse("capital"));
		assertEquals(Optional.of(new SettlementQuery(false, "minecraft:plains")),
			SettlementQuery.parse("village_plains"));
		assertEquals(Optional.of(new SettlementQuery(true, "minecraft:snowy_taiga")),
			SettlementQuery.parse("capital_snowy_taiga"));
		assertEquals(Optional.empty(), SettlementQuery.parse("village_"));
		assertEquals(Optional.empty(), SettlementQuery.parse("outpost"));
	}

	@Test
	void matchesCapitalAndBiome() {
		SettlementSite plainsVillage = new SettlementSite(new SiteKey(0, 0, 1), false, 100, 200, 65,
			"minecraft:plains", 1L);
		SettlementSite desertCapital = new SettlementSite(new SiteKey(0, 0, 0), true, 300, 400, 70,
			"minecraft:desert", 2L);

		SettlementQuery anyVillage = SettlementQuery.parse("village").orElseThrow();
		SettlementQuery plainsOnly = SettlementQuery.parse("village_plains").orElseThrow();
		SettlementQuery desertCapitalQuery = SettlementQuery.parse("capital_desert").orElseThrow();

		assertTrue(anyVillage.matches(plainsVillage));
		assertFalse(anyVillage.matches(desertCapital));
		assertTrue(plainsOnly.matches(plainsVillage));
		assertFalse(desertCapitalQuery.matches(plainsVillage));
		assertTrue(desertCapitalQuery.matches(desertCapital));
	}

	@Test
	void findsNearestSiteMatchingBiome() {
		WorldSampler sampler = new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				return Land.FARMLAND;
			}

			@Override
			public String biome(int x, int z) {
				return x < 768 ? "minecraft:plains" : "minecraft:desert";
			}

			@Override
			public int seaLevel() {
				return 63;
			}

			@Override
			public int naturalY(int x, int z) {
				return 65;
			}

			@Override
			public int roughY(int x, int z) {
				return 65;
			}
		};
		SettlementSites sites = new SettlementSites(123L, sampler);
		SettlementSite desertVillage = SettlementQuery.findNearest(sites, 0, 0, 2,
			List.of(SettlementQuery.parse("village_desert").orElseThrow())).orElseThrow();
		assertFalse(desertVillage.capital());
		assertEquals("minecraft:desert", desertVillage.biome());

		SettlementSite anyCapital = SettlementQuery.findNearest(sites, 0, 0, 2,
			List.of(SettlementQuery.parse("capital").orElseThrow())).orElseThrow();
		assertTrue(anyCapital.capital());
	}

	@Test
	void structureJsonFilesMatchFarmlandBiomesAndQueries() throws IOException {
		Path farmland = Path.of("src/main/resources/data/civilizations/tags/worldgen/biome/farmland.json");
		List<String> biomes = JsonParser.parseString(Files.readString(farmland)).getAsJsonObject()
			.getAsJsonArray("values").asList().stream().map(JsonElement::getAsString).toList();
		Path structureDir = Path.of("src/main/resources/data/civilizations/worldgen/structure");
		for (String biome : biomes) {
			String shortName = biome.substring("minecraft:".length());
			assertTrue(Files.exists(structureDir.resolve("village_" + shortName + ".json")), biome);
			assertTrue(Files.exists(structureDir.resolve("capital_" + shortName + ".json")), biome);
		}
		try (Stream<Path> files = Files.list(structureDir)) {
			List<Path> jsonFiles = files.filter(p -> p.toString().endsWith(".json")).toList();
			assertFalse(jsonFiles.isEmpty());
			for (Path file : jsonFiles) {
				String name = file.getFileName().toString();
				String path = name.substring(0, name.length() - ".json".length());
				assertTrue(SettlementQuery.parse(path).isPresent(), name);
			}
		}
	}
}
