package io.github.suhass3106.civilizations.sim.rail.build;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class BridgePier {
	public static final int EVERY = 12;
	public static final String MOSSY = "minecraft:mossy_stone_bricks";
	public static final String CRACKED = "minecraft:cracked_stone_bricks";
	public static final String ARCH_SLAB = "minecraft:stone_brick_slab[type=top]";
	public static final Set<String> PIER_BLOCKS = Set.of(RailVoxelizer.BRICKS, MOSSY, CRACKED);
	private static final int HALF_THICKNESS = 1;
	private static final int FOOTING_REACH = 2;
	private static final int FOOTING_HEIGHT = 3;
	private static final int MIN_ARCH_HEIGHT = 8;
	private static final int[] ARCH_HALVES = {6, 4, 2, 1, 1};
	private static final int MOSSY_IN_100 = 15;
	private static final int CRACKED_IN_100 = 8;

	private BridgePier() {
	}

	public static Map<Integer, String> blocks(int slice, int x, int z, int top, int ground, int maxHeight) {
		Map<Integer, String> column = new TreeMap<>();
		int phase = Math.floorMod(slice, EVERY);
		int fromPier = Math.min(phase, EVERY - phase);
		int height = top - ground + 1;
		int bottom = Math.max(ground, top - maxHeight + 1);
		if (fromPier <= HALF_THICKNESS) {
			stack(column, x, z, bottom, top);
			return column;
		}
		if (fromPier == FOOTING_REACH && bottom == ground) {
			stack(column, x, z, ground, Math.min(top, ground + FOOTING_HEIGHT - 1));
		}
		if (height >= MIN_ARCH_HEIGHT) {
			arch(column, x, z, top, ARCH_HALVES[Math.min(fromPier - FOOTING_REACH, ARCH_HALVES.length - 1)]);
		}
		return column;
	}

	private static void arch(Map<Integer, String> column, int x, int z, int top, int halves) {
		int full = halves / 2;
		stack(column, x, z, top - full + 1, top);
		if (halves % 2 == 1) {
			column.put(top - full, ARCH_SLAB);
		}
	}

	private static void stack(Map<Integer, String> column, int x, int z, int from, int to) {
		for (int y = from; y <= to; y++) {
			column.put(y, weathered(x, y, z));
		}
	}

	private static String weathered(int x, int y, int z) {
		int roll = Math.floorMod(hash(x, y, z), 100);
		if (roll < MOSSY_IN_100) {
			return MOSSY;
		}
		return roll < MOSSY_IN_100 + CRACKED_IN_100 ? CRACKED : RailVoxelizer.BRICKS;
	}

	private static int hash(int x, int y, int z) {
		int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		return h ^ h >>> 15;
	}
}
