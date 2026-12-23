package io.github.suhass3106.civilizations.worldgen;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

public final class GeneratorSampler implements WorldSampler {
	private static final int DEPTH_SPAN = 64;
	private static final int GRID = 16;
	private static final int PROBE_DEPTH = 24;
	private static final int MAX_GRID_HEIGHTS = 65536;

	private static final class LastBiome {
		int qx = Integer.MIN_VALUE;
		int qz = Integer.MIN_VALUE;
		Holder<Biome> biome;
	}

	private final NoiseBasedChunkGenerator generator;
	private final LevelHeightAccessor heights;
	private final RandomState state;
	private final Cache<Long, Integer> gridHeights = CacheBuilder.newBuilder().maximumSize(MAX_GRID_HEIGHTS).build();
	private final ThreadLocal<LastBiome> lastBiome = ThreadLocal.withInitial(LastBiome::new);

	public GeneratorSampler(NoiseBasedChunkGenerator generator, LevelHeightAccessor heights, RandomState state) {
		this.generator = generator;
		this.heights = heights;
		this.state = state;
	}

	@Override
	public Land land(int x, int z) {
		return LandTags.land(surfaceBiome(x, z));
	}

	@Override
	public String biome(int x, int z) {
		return surfaceBiome(x, z).getRegisteredName();
	}

	@Override
	public int seaLevel() {
		return generator.getSeaLevel();
	}

	@Override
	public int naturalY(int x, int z) {
		int gridX = Math.floorDiv(x, GRID);
		int gridZ = Math.floorDiv(z, GRID);
		double alongX = Math.floorMod(x, GRID) / (double) GRID;
		double alongZ = Math.floorMod(z, GRID) / (double) GRID;
		int y00 = gridHeight(gridX, gridZ);
		if (alongX == 0 && alongZ == 0) {
			return y00;
		}
		if (alongZ == 0) {
			return (int) Math.round(Mth.lerp(alongX, y00, gridHeight(gridX + 1, gridZ)));
		}
		if (alongX == 0) {
			return (int) Math.round(Mth.lerp(alongZ, y00, gridHeight(gridX, gridZ + 1)));
		}
		return (int) Math.round(Mth.lerp2(alongX, alongZ,
			y00, gridHeight(gridX + 1, gridZ),
			gridHeight(gridX, gridZ + 1), gridHeight(gridX + 1, gridZ + 1)));
	}

	@Override
	public int roughY(int x, int z) {
		double atZero = depth(x, 0, z);
		double perBlock = (atZero - depth(x, DEPTH_SPAN, z)) / DEPTH_SPAN;
		return perBlock > 0 ? (int) Math.round(atZero / perBlock) : seaLevel();
	}

	private double depth(int x, int y, int z) {
		return state.router().depth().compute(new DensityFunction.SinglePointContext(x, y, z));
	}

	private Holder<Biome> surfaceBiome(int x, int z) {
		int qx = QuartPos.fromBlock(x);
		int qz = QuartPos.fromBlock(z);
		LastBiome cached = lastBiome.get();
		if (cached.biome != null && cached.qx == qx && cached.qz == qz) {
			return cached.biome;
		}
		Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(qx, QuartPos.fromBlock(heights.getMaxY()),
			qz, state.sampler());
		cached.qx = qx;
		cached.qz = qz;
		cached.biome = biome;
		return biome;
	}

	private int gridHeight(int gridX, int gridZ) {
		long key = ChunkPos.pack(gridX, gridZ);
		Integer known = gridHeights.getIfPresent(key);
		if (known != null) {
			return known;
		}
		int height = groundY(gridX * GRID, gridZ * GRID);
		gridHeights.put(key, height);
		return height;
	}

	private int groundY(int x, int z) {
		int bottomY = Math.floorDiv(roughY(x, z) - PROBE_DEPTH, SectionPos.SECTION_SIZE) * SectionPos.SECTION_SIZE;
		if (bottomY > heights.getMinY() && bottomY < heights.getMaxY()) {
			LevelHeightAccessor upper = LevelHeightAccessor.create(bottomY, heights.getMaxY() + 1 - bottomY);
			int found = baseHeight(x, z, upper);
			if (found > bottomY) {
				return found - 1;
			}
		}
		return baseHeight(x, z, heights) - 1;
	}

	private int baseHeight(int x, int z, LevelHeightAccessor range) {
		return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, range, state);
	}
}
