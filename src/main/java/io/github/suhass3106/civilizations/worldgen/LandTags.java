package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.world.Land;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

public final class LandTags {
	public static final TagKey<Biome> FARMLAND = tag("farmland");
	public static final TagKey<Biome> FOREST = tag("forest");
	public static final TagKey<Biome> JUNGLE = tag("jungle");
	public static final TagKey<Biome> ROCKY = tag("rocky");

	private LandTags() {
	}

	public static Land land(Holder<Biome> biome) {
		if (biome.is(BiomeTags.IS_OCEAN)) {
			return Land.OCEAN;
		}
		if (biome.is(BiomeTags.IS_RIVER)) {
			return Land.RIVER;
		}
		if (biome.is(FARMLAND)) {
			return Land.FARMLAND;
		}
		if (biome.is(FOREST)) {
			return Land.FOREST;
		}
		if (biome.is(JUNGLE)) {
			return Land.JUNGLE;
		}
		return biome.is(ROCKY) ? Land.ROCKY : Land.OTHER;
	}

	private static TagKey<Biome> tag(String name) {
		return TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}
}
