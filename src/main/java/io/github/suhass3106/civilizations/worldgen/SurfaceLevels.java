package io.github.suhass3106.civilizations.worldgen;

import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.IntSupplier;
import net.minecraft.core.QuartPos;

public final class SurfaceLevels {
	private static final int SIDE_BITS = 9;
	private static final int SIDE_MASK = (1 << SIDE_BITS) - 1;
	private static final int LEVEL_BITS = 16;
	private static final int LEVEL_OFFSET = 1 << (LEVEL_BITS - 1);
	private static final int LEVEL_MASK = (1 << LEVEL_BITS) - 1;
	private static final int COLUMN_BITS = 24;
	private static final long COLUMN_MASK = (1L << COLUMN_BITS) - 1;

	private final AtomicLongArray entries = new AtomicLongArray(1 << (2 * SIDE_BITS));

	public int at(int blockX, int blockZ, IntSupplier compute) {
		int quartX = QuartPos.fromBlock(blockX);
		int quartZ = QuartPos.fromBlock(blockZ);
		int index = (quartX & SIDE_MASK) << SIDE_BITS | quartZ & SIDE_MASK;
		long column = ((quartX & COLUMN_MASK) << COLUMN_BITS | quartZ & COLUMN_MASK) << LEVEL_BITS;
		long known = entries.getOpaque(index);
		if (known != 0 && (known & ~(long) LEVEL_MASK) == column) {
			return (int) (known & LEVEL_MASK) - LEVEL_OFFSET;
		}
		int level = compute.getAsInt();
		entries.setOpaque(index, column | level + LEVEL_OFFSET);
		return level;
	}
}
