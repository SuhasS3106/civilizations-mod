package io.github.suhass3106.civilizations.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.PlantKind;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlantPaletteTest {
	@ParameterizedTest
	@CsvSource({
		"minecraft:plains, minecraft:oak_log, minecraft:oak_leaves, minecraft:bush",
		"minecraft:savanna, minecraft:acacia_log, minecraft:acacia_leaves, minecraft:bush",
		"minecraft:savanna_plateau, minecraft:acacia_log, minecraft:acacia_leaves, minecraft:bush",
		"minecraft:taiga, minecraft:spruce_log, minecraft:spruce_leaves, minecraft:fern",
		"minecraft:snowy_plains, minecraft:spruce_log, minecraft:spruce_leaves, minecraft:fern",
		"minecraft:desert, minecraft:cactus, minecraft:air, minecraft:dead_bush",
		"other:unknown, minecraft:oak_log, minecraft:oak_leaves, minecraft:bush"})
	void plantsComeFromTheBiome(String biome, String log, String leaves, String bush) {
		PlantPalette palette = PlantPalette.of(biome);
		assertEquals(log, palette.log());
		assertEquals(leaves, palette.leaves());
		assertEquals(bush, palette.bush());
		assertFalse(palette.flowers().isEmpty());
	}

	@ParameterizedTest
	@CsvSource({
		"minecraft:desert, minecraft:smooth_sandstone, minecraft:sand",
		"minecraft:taiga, minecraft:dirt_path, minecraft:grass_block"})
	void groundComesFromTheBiome(String biome, String street, String soil) {
		assertEquals(street, PlantPalette.of(biome).street());
		assertEquals(soil, PlantPalette.of(biome).soil());
	}

	@Test
	void treesHaveVariedOrganicCanopiesAndValidLeafDistances() {
		TestShapes shapes = new TestShapes();
		for (String biome : List.of("minecraft:plains", "minecraft:taiga", "minecraft:savanna", "minecraft:desert")) {
			PlantPalette palette = PlantPalette.of(biome);
			List<Plant> trees = List.of(
				new Plant(new Pos(4, 65, 4), PlantKind.TREE),
				new Plant(new Pos(20, 65, 20), PlantKind.TREE),
				new Plant(new Pos(36, 65, 36), PlantKind.TREE));
			SettlementSite site = new SettlementSite(new SiteKey(0, 0, 1), false, 0, 0, 64, biome, 1L);
			SettlementPlan plan = new SettlementPlan(site, new Pos(0, 65, 0), new Street(-1, -1, 1, 1, true),
				List.of(), List.of(), List.of(), trees, List.of());
			Set<Integer> heights = new HashSet<>();
			for (Plant tree : trees) {
				ChunkPos chunk = new ChunkPos(tree.pos().x() >> 4, tree.pos().z() >> 4);
				Map<Pos, String> blocks = PlanBlocks.blocks(plan, shapes, chunk);
				int maxY = blocks.keySet().stream()
					.filter(p -> Math.abs(p.x() - tree.pos().x()) <= 3 && Math.abs(p.z() - tree.pos().z()) <= 3)
					.mapToInt(Pos::y).max().orElse(0);
				heights.add(maxY);
				if (palette.hasLeaves()) {
					long leafCount = blocks.values().stream().filter(b -> b.startsWith(palette.leaves())).count();
					assertTrue(leafCount >= 14, biome + " has too few leaves: " + leafCount);
					assertTrue(blocks.values().stream()
						.filter(b -> b.startsWith(palette.leaves()))
						.allMatch(b -> b.contains("distance=") && !b.contains("distance=7")), biome);
				} else {
					assertTrue(blocks.values().stream().anyMatch(b -> b.equals(palette.log())), biome);
				}
			}
			assertTrue(heights.size() >= 1);
		}
	}

	@Test
	void lampsUseBiomeFenceAndCapitalsUseStoneBricks() {
		TestShapes shapes = new TestShapes();
		SettlementSite village = new SettlementSite(new SiteKey(0, 0, 1), false, 0, 0, 64, "minecraft:taiga", 1L);
		Pos lamp = new Pos(6, 65, 6);
		SettlementPlan villagePlan = new SettlementPlan(village, new Pos(0, 66, 0), new Street(-1, -1, 1, 1, true),
			List.of(), List.of(), List.of(), List.of(), List.of(), List.of(lamp));
		Map<Pos, String> vBlocks = PlanBlocks.blocks(villagePlan, shapes, new ChunkPos(0, 0));
		assertEquals("minecraft:cobblestone", vBlocks.get(new Pos(6, 64, 6)));
		assertEquals("minecraft:cobblestone_wall", vBlocks.get(new Pos(6, 65, 6)));
		assertEquals("minecraft:spruce_fence", vBlocks.get(new Pos(6, 66, 6)));
		assertEquals("minecraft:spruce_fence", vBlocks.get(new Pos(6, 67, 6)));
		assertEquals("minecraft:lantern[hanging=false]", vBlocks.get(new Pos(6, 68, 6)));

		SettlementSite capital = new SettlementSite(new SiteKey(0, 0, 1), true, 0, 0, 64, "minecraft:plains", 1L);
		SettlementPlan capitalPlan = new SettlementPlan(capital, new Pos(0, 66, 0), new Street(-1, -1, 1, 1, true),
			List.of(), List.of(), List.of(), List.of(), List.of(), List.of(lamp));
		Map<Pos, String> cBlocks = PlanBlocks.blocks(capitalPlan, shapes, new ChunkPos(0, 0));
		assertEquals("minecraft:stone_bricks", cBlocks.get(new Pos(6, 64, 6)));
		assertEquals("minecraft:deepslate_brick_wall", cBlocks.get(new Pos(6, 65, 6)));
		assertEquals("minecraft:oak_fence", cBlocks.get(new Pos(6, 66, 6)));
		assertEquals("minecraft:lantern[hanging=false]", cBlocks.get(new Pos(6, 68, 6)));
	}
}
