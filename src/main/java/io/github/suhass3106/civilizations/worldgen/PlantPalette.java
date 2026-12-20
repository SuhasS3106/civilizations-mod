package io.github.suhass3106.civilizations.worldgen;

import java.util.List;

public record PlantPalette(String log, String leaves, List<String> flowers, String bush, String soil, String street) {
	private static final String AIR = "minecraft:air";
	private static final String GRASS = "minecraft:grass_block";
	private static final String PATH = "minecraft:dirt_path";

	private static final PlantPalette OAK = new PlantPalette("minecraft:oak_log", "minecraft:oak_leaves",
		List.of("minecraft:dandelion", "minecraft:poppy", "minecraft:cornflower", "minecraft:oxeye_daisy"),
		"minecraft:bush", GRASS, PATH);
	private static final PlantPalette ACACIA = new PlantPalette("minecraft:acacia_log", "minecraft:acacia_leaves",
		List.of("minecraft:dandelion", "minecraft:orange_tulip"), "minecraft:bush", GRASS, PATH);
	private static final PlantPalette SPRUCE = new PlantPalette("minecraft:spruce_log", "minecraft:spruce_leaves",
		List.of("minecraft:dandelion", "minecraft:poppy"), "minecraft:fern", GRASS, PATH);
	private static final PlantPalette CACTUS = new PlantPalette("minecraft:cactus", AIR,
		List.of("minecraft:dead_bush"), "minecraft:dead_bush", "minecraft:sand", "minecraft:smooth_sandstone");

	public static PlantPalette of(String biome) {
		return switch (biome) {
			case "minecraft:savanna", "minecraft:savanna_plateau" -> ACACIA;
			case "minecraft:taiga", "minecraft:snowy_taiga", "minecraft:snowy_plains" -> SPRUCE;
			case "minecraft:desert" -> CACTUS;
			default -> OAK;
		};
	}

	public boolean hasLeaves() {
		return !leaves.equals(AIR);
	}

	public String fence() {
		if (log.contains("spruce")) {
			return "minecraft:spruce_fence";
		}
		if (log.contains("acacia")) {
			return "minecraft:acacia_fence";
		}
		return "minecraft:oak_fence";
	}
}
