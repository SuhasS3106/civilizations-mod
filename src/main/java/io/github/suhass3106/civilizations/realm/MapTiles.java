package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.ui.view.MapTerrain;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

public final class MapTiles {
	public static final int MARGIN = 8;
	public static final long REFRESH_TICKS = 200;
	private static final int DEEP_WATER_DEPTH = 3;

	private record Cached(ViewPart.MapPart part, long capturedAt) {
	}

	private record Sampled(boolean loaded, byte value) {
	}

	private final Map<Integer, Cached> cache = new HashMap<>();

	public ViewPart.MapPart capture(ServerLevel level, Village village) {
		long now = level.getGameTime();
		Cached cached = cache.get(village.id);
		if (cached != null && now - cached.capturedAt() < REFRESH_TICKS) {
			return cached.part();
		}
		int half = village.buildRadius + MARGIN;
		int size = 2 * half + 1;
		int minX = village.centre.x() - half;
		int minZ = village.centre.z() - half;
		boolean sameGrid = cached != null && cached.part().minX() == minX && cached.part().minZ() == minZ
			&& cached.part().size() == size;
		ChunkCache chunks = new ChunkCache(level);
		byte[] colours = new byte[size * size];
		for (int dz = 0; dz < size; dz++) {
			for (int dx = 0; dx < size; dx++) {
				int index = dz * size + dx;
				Sampled sample = sampleAt(level, chunks, minX + dx, minZ + dz);
				if (sample.loaded()) {
					colours[index] = sample.value();
				} else if (sameGrid) {
					colours[index] = cached.part().colours()[index];
				}
			}
		}
		int revision = cached == null ? 1 : cached.part().revision();
		if (cached != null && !(sameGrid && Arrays.equals(colours, cached.part().colours()))) {
			revision++;
		}
		ViewPart.MapPart part = new ViewPart.MapPart(revision, minX, minZ, size, colours);
		cache.put(village.id, new Cached(part, now));
		return part;
	}

	private static final class ChunkCache {
		private final ServerLevel level;
		private int lastX = Integer.MIN_VALUE;
		private int lastZ = Integer.MIN_VALUE;
		private LevelChunk lastChunk;

		private ChunkCache(ServerLevel level) {
			this.level = level;
		}

		private LevelChunk get(int cx, int cz) {
			if (cx == lastX && cz == lastZ) {
				return lastChunk;
			}
			lastX = cx;
			lastZ = cz;
			lastChunk = level.getChunkSource().getChunkNow(cx, cz);
			return lastChunk;
		}
	}

	private static Sampled sampleAt(ServerLevel level, ChunkCache chunks, int x, int z) {
		LevelChunk chunk = chunks.get(x >> 4, z >> 4);
		if (chunk == null) {
			return new Sampled(false, (byte) 0);
		}
		int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
		BlockPos pos = new BlockPos(x, top, z);
		BlockState state = chunk.getBlockState(pos);
		BlockState above = top + 1 <= level.getMaxY() ? chunk.getBlockState(pos.above()) : Blocks.AIR.defaultBlockState();
		MapTerrain.Kind kind = classify(chunk, pos, state, above);
		int variant = variantFor(kind, state, above);
		int shade = shadeAt(chunks, x, z, top);
		return new Sampled(true, MapTerrain.pack(kind, shade, variant));
	}

	private static MapTerrain.Kind classify(LevelChunk chunk, BlockPos pos, BlockState state, BlockState above) {
		if (above.is(BlockTags.CROPS) || state.is(Blocks.HAY_BLOCK)) {
			return MapTerrain.Kind.CROPS;
		}
		if (state.is(Blocks.FARMLAND)) {
			return MapTerrain.Kind.FARMLAND;
		}
		if (above.is(BlockTags.SNOW) || state.is(BlockTags.SNOW) || state.is(BlockTags.ICE)) {
			return MapTerrain.Kind.SNOW;
		}
		if (state.getFluidState().is(FluidTags.WATER) || state.is(Blocks.WATER)) {
			return isDeepWater(chunk, pos) ? MapTerrain.Kind.DEEP_WATER : MapTerrain.Kind.WATER;
		}
		if (state.is(BlockTags.LEAVES)) {
			return MapTerrain.Kind.TREE_CANOPY;
		}
		if (state.is(Blocks.GRASS_BLOCK)) {
			if (above.is(BlockTags.FLOWERS) || above.is(BlockTags.SMALL_FLOWERS)
				|| above.is(Blocks.SHORT_GRASS) || above.is(Blocks.TALL_GRASS) || above.is(Blocks.FERN)) {
				return MapTerrain.Kind.MEADOW;
			}
			return MapTerrain.Kind.GRASS;
		}
		if (state.is(Blocks.PODZOL) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)
			|| state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.MYCELIUM)) {
			return MapTerrain.Kind.FOREST_FLOOR;
		}
		if (state.is(Blocks.DIRT_PATH) || state.is(Blocks.DIRT) || state.is(Blocks.PACKED_MUD)
			|| state.is(Blocks.MUD)) {
			return MapTerrain.Kind.PATH_DIRT;
		}
		if (state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE)
			|| state.is(Blocks.COBBLESTONE_SLAB) || state.is(Blocks.COBBLESTONE_STAIRS)
			|| state.is(BlockTags.STONE_BRICKS) || state.is(Blocks.GRAVEL)
			|| state.is(Blocks.SMOOTH_STONE) || state.is(Blocks.POLISHED_ANDESITE)
			|| state.is(Blocks.STONE_BRICK_SLAB) || state.is(Blocks.STONE_BRICK_STAIRS)) {
			return MapTerrain.Kind.PATH_STONE;
		}
		if (state.is(BlockTags.SAND) || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE)) {
			return MapTerrain.Kind.SAND;
		}
		if (state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS) || state.is(BlockTags.WOODEN_SLABS)
			|| state.is(BlockTags.WOODEN_STAIRS) || state.is(BlockTags.WOODEN_FENCES)) {
			return MapTerrain.Kind.WOOD;
		}
		if (state.is(BlockTags.TERRACOTTA) || state.is(Blocks.BRICKS) || state.is(Blocks.BRICK_STAIRS)
			|| state.is(Blocks.BRICK_SLAB)) {
			return MapTerrain.Kind.ROOF;
		}
		if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.ANDESITE)
			|| state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE) || state.is(Blocks.TUFF)) {
			return MapTerrain.Kind.STONE;
		}
		return MapTerrain.Kind.STONE;
	}

	private static boolean isDeepWater(LevelChunk chunk, BlockPos pos) {
		if (pos.getY() - DEEP_WATER_DEPTH < chunk.getMinY()) {
			return false;
		}
		return chunk.getBlockState(pos.below(DEEP_WATER_DEPTH)).getFluidState().is(FluidTags.WATER);
	}

	private static int variantFor(MapTerrain.Kind kind, BlockState state, BlockState above) {
		if (kind == MapTerrain.Kind.TREE_CANOPY) {
			if (state.is(Blocks.SPRUCE_LEAVES)) {
				return MapTerrain.VARIANT_PINE;
			}
			if (state.is(Blocks.BIRCH_LEAVES) || state.is(Blocks.PALE_OAK_LEAVES)) {
				return MapTerrain.VARIANT_BIRCH;
			}
			if (state.is(Blocks.DARK_OAK_LEAVES)) {
				return MapTerrain.VARIANT_DARK;
			}
			return MapTerrain.VARIANT_OAK;
		}
		if (kind == MapTerrain.Kind.MEADOW) {
			return above.is(BlockTags.FLOWERS) || above.is(BlockTags.SMALL_FLOWERS) ? 1 : 0;
		}
		if (kind == MapTerrain.Kind.CROPS) {
			if (above.is(Blocks.CARROTS) || above.is(Blocks.POTATOES)) {
				return 1;
			}
			if (above.is(Blocks.BEETROOTS)) {
				return 2;
			}
			return 0;
		}
		return 0;
	}

	private static int shadeAt(ChunkCache chunks, int x, int z, int top) {
		int north = heightAt(chunks, x, z - 1, top);
		int west = heightAt(chunks, x - 1, z, top);
		int delta = (top - north) + (top - west);
		if (delta <= -3) {
			return MapTerrain.SHADE_DROP;
		}
		if (delta < 0) {
			return MapTerrain.SHADE_SLOPE;
		}
		return delta > 0 ? MapTerrain.SHADE_RAISED : MapTerrain.SHADE_FLAT;
	}

	private static int heightAt(ChunkCache chunks, int x, int z, int fallback) {
		LevelChunk chunk = chunks.get(x >> 4, z >> 4);
		if (chunk == null) {
			return fallback;
		}
		return chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
	}
}
