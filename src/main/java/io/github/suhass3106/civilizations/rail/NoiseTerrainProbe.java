package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.rail.plan.TerrainProbe;
import io.github.suhass3106.civilizations.worldgen.PlannedLevel;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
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
	private static final int NOISE_CELL = 4;

	private record Water(boolean isOcean, boolean isRiver) {
	}

	private final ChunkGenerator generator;
	private final RandomState randomState;
	private final BiomeSource biomeSource;
	private final Climate.Sampler sampler;
	private final LevelHeightAccessor heights;
	private final Map<Long, Integer> corners = new HashMap<>();
	private final Map<Long, Integer> grounds = new HashMap<>();
	private final Map<Long, Water> waters = new HashMap<>();

	public NoiseTerrainProbe(ServerLevel level) {
		this.generator = level.getChunkSource().getGenerator();
		this.randomState = level.getChunkSource().randomState();
		this.biomeSource = generator.getBiomeSource();
		this.sampler = randomState.sampler();
		this.heights = level;
	}

	@Override
	public int groundY(int x, int z) {
		return grounds.computeIfAbsent(ChunkPos.pack(x, z), key -> shapedY(x, z, naturalY(x, z)));
	}

	private int naturalY(int x, int z) {
		int west = Math.floorDiv(x, NOISE_CELL) * NOISE_CELL;
		int north = Math.floorDiv(z, NOISE_CELL) * NOISE_CELL;
		return (int) Math.round(Mth.lerp2((x - west) / (double) NOISE_CELL, (z - north) / (double) NOISE_CELL,
			cornerY(west, north), cornerY(west + NOISE_CELL, north), cornerY(west, north + NOISE_CELL),
			cornerY(west + NOISE_CELL, north + NOISE_CELL)));
	}

	private int cornerY(int x, int z) {
		return corners.computeIfAbsent(ChunkPos.pack(x, z), key ->
			generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, randomState));
	}

	@Override
	public boolean ocean(int x, int z) {
		return water(x, z).isOcean;
	}

	@Override
	public boolean river(int x, int z) {
		return water(x, z).isRiver;
	}

	@Override
	public OptionalInt roadY(int x, int z) {
		return PlannedLevel.of(randomState).stream()
			.flatMap(planned -> planned.ground().roadColumns(x, z, x, z).stream())
			.filter(road -> road.x() == x && road.z() == z)
			.mapToInt(road -> road.y() + 1)
			.findFirst();
	}

	private Water water(int x, int z) {
		int quartX = QuartPos.fromBlock(x);
		int quartZ = QuartPos.fromBlock(z);
		return waters.computeIfAbsent(ChunkPos.pack(quartX, quartZ), key -> {
			var biome = biomeSource.getNoiseBiome(quartX, QuartPos.fromBlock(generator.getSeaLevel()), quartZ, sampler);
			return new Water(biome.is(BiomeTags.IS_OCEAN), biome.is(BiomeTags.IS_RIVER));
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
