package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.Land;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biome;

public final class LandTagsGameTest {
	private static final Map<Land, Set<String>> WANTED = Map.of(
		Land.FARMLAND, Set.of("plains", "sunflower_plains", "meadow", "savanna", "savanna_plateau", "desert",
			"snowy_plains", "taiga", "snowy_taiga"),
		Land.FOREST, Set.of("forest", "flower_forest", "birch_forest", "old_growth_birch_forest", "dark_forest",
			"pale_garden", "old_growth_pine_taiga", "old_growth_spruce_taiga"),
		Land.JUNGLE, Set.of("jungle", "sparse_jungle", "bamboo_jungle"),
		Land.ROCKY, Set.of("badlands", "eroded_badlands", "wooded_badlands", "windswept_hills",
			"windswept_gravelly_hills", "stony_shore", "jagged_peaks", "frozen_peaks", "stony_peaks"),
		Land.RIVER, Set.of("river", "frozen_river"),
		Land.OCEAN, Set.of("ocean", "deep_ocean", "warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "cold_ocean",
			"deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean"));

	@GameTest
	public void everyOverworldBiomeHasALand(GameTestHelper context) {
		Registry<Biome> biomes = context.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Map<Land, Set<String>> found = biomes.listElements().collect(Collectors.groupingBy(LandTags::land,
			Collectors.mapping(biome -> biome.key().identifier().getPath(), Collectors.toCollection(TreeSet::new))));
		WANTED.forEach((land, names) -> context.assertTrue(new TreeSet<>(names).equals(found.get(land)),
			land + " has " + found.get(land)));
		context.succeed();
	}
}
