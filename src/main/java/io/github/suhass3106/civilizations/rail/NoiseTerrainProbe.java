package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

public final class NoiseTerrainProbe implements TerrainProbe {
	private record Column(int groundY, boolean ocean, boolean river) {
	}

	private final ChunkGenerator generator;
	private final RandomState randomState;
	private final BiomeSource biomeSource;
	private final Climate.Sampler sampler;
	private final LevelHeightAccessor heights;
	private final Map<Long, Column> columns = new HashMap<>();

	public NoiseTerrainProbe(ServerLevel level) {
		this.generator = level.getChunkSource().getGenerator();
		this.randomState = level.getChunkSource().randomState();
		this.biomeSource = generator.getBiomeSource();
		this.sampler = randomState.sampler();
		this.heights = level;
	}

	@Override
	public int groundY(int x, int z) {
		return column(x, z).groundY;
	}

	@Override
	public boolean ocean(int x, int z) {
		return column(x, z).ocean;
	}

	@Override
	public boolean river(int x, int z) {
		return column(x, z).river;
	}

	@Override
	public OptionalInt roadY(int x, int z) {
		return PlannedLevel.of(randomState).stream()
			.flatMap(planned -> planned.ground().roadColumns(x, z, x, z).stream())
			.filter(road -> road.x() == x && road.z() == z)
			.mapToInt(road -> road.y() + 1)
			.findFirst();
	}

	private Column column(int x, int z) {
		return columns.computeIfAbsent((x & 0xFFFFFFFFL) | ((long) z << 32), key -> {
			int y = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, randomState);
			var biome = biomeSource.getNoiseBiome(x >> 2, y >> 2, z >> 2, sampler);
			return new Column(shapedY(x, z, y), biome.is(BiomeTags.IS_OCEAN), biome.is(BiomeTags.IS_RIVER));
		});
	}

	private int shapedY(int x, int z, int naturalY) {
		return PlannedLevel.of(randomState)
			.flatMap(planned -> planned.shape(ChunkPos.containing(new BlockPos(x, 0, z))))
			.flatMap(shape -> shape.at(x, z))
			.map(column -> Math.max(Mth.floor(column.surfaceY()) + 1, generator.getSeaLevel()))
			.orElse(naturalY);
	}
}
