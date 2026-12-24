package io.github.suhass3106.civilizations.river;

import io.github.suhass3106.civilizations.sim.world.RiverDrainage;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public record RiverTile(int seaLevel, byte[] angles) {
	public static final int CELLS = RiverDrainage.TILE_CELLS;
	public static final int BLOCKS = QuartPos.toBlock(CELLS);
	public static final double STRENGTH = 0.3;

	private static final int DEEPEST = 16;

	public static long keyAt(int blockX, int blockZ) {
		return ChunkPos.pack(Math.floorDiv(blockX, BLOCKS), Math.floorDiv(blockZ, BLOCKS));
	}

	public static RiverTile still(int seaLevel) {
		byte[] angles = new byte[CELLS * CELLS];
		Arrays.fill(angles, RiverDrainage.STILL);
		return new RiverTile(seaLevel, angles);
	}

	public boolean isStill() {
		for (byte angle : angles) {
			if (angle != RiverDrainage.STILL) {
				return false;
			}
		}
		return true;
	}

	public Vec3 currentAt(BlockPos pos) {
		if (pos.getY() >= seaLevel || pos.getY() < seaLevel - DEEPEST) {
			return Vec3.ZERO;
		}
		int cellX = Math.floorMod(QuartPos.fromBlock(pos.getX()), CELLS);
		int cellZ = Math.floorMod(QuartPos.fromBlock(pos.getZ()), CELLS);
		byte encoded = angles[cellZ * CELLS + cellX];
		if (encoded == RiverDrainage.STILL) {
			return Vec3.ZERO;
		}
		double angle = RiverDrainage.decode(encoded);
		return new Vec3(Math.cos(angle) * STRENGTH, 0, Math.sin(angle) * STRENGTH);
	}
}
