package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.levelgen.Heightmap;

public final class MapTiles {
	public static final int MARGIN = 8;
	public static final long REFRESH_TICKS = 200;

	private record Cached(ViewPart.MapPart part, long capturedAt) {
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
		byte[] colours = new byte[size * size];
		for (int dz = 0; dz < size; dz++) {
			for (int dx = 0; dx < size; dx++) {
				int index = dz * size + dx;
				OptionalColour colour = colourAt(level, minX + dx, minZ + dz);
				if (colour.loaded()) {
					colours[index] = colour.value();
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

	private record OptionalColour(boolean loaded, byte value) {
	}

	private static OptionalColour colourAt(ServerLevel level, int x, int z) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
		if (chunk == null) {
			return new OptionalColour(false, (byte) 0);
		}
		int top = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15) - 1;
		BlockPos pos = new BlockPos(x, top, z);
		BlockState state = chunk.getBlockState(pos);
		MapColor colour = state.getMapColor(level, pos);
		return new OptionalColour(true, colour.getPackedId(brightness(level, x, z, top)));
	}

	private static MapColor.Brightness brightness(ServerLevel level, int x, int z, int top) {
		LevelChunk north = level.getChunkSource().getChunkNow(x >> 4, (z - 1) >> 4);
		if (north == null) {
			return MapColor.Brightness.NORMAL;
		}
		int northTop = north.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, (z - 1) & 15) - 1;
		if (top > northTop) {
			return MapColor.Brightness.HIGH;
		}
		return top < northTop ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
	}
}
