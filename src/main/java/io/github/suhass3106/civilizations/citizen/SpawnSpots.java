package io.github.suhass3106.civilizations.citizen;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class SpawnSpots {
	static final int MAX_RING = 4;
	private static final int MAX_GROUND_RING = 14;
	private static final int MAX_GROUND_RISE = 1;
	private static final int MAX_GROUND_DROP = 8;
	private static final int[] FEET_OFFSETS = {0, 1, -1};
	private static final double INDOOR_PENALTY = 1000.0;

	private SpawnSpots() {
	}

	public static BlockPos onGround(ServerLevel level, BlockPos centre, EntityType<?> type) {
		for (int ring = 0; ring <= MAX_GROUND_RING; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring
							|| !isLoaded(level, centre.getX() + dx, centre.getZ() + dz)) {
						continue;
					}
					BlockPos top = topAt(level, centre.getX() + dx, centre.getZ() + dz);
					int rise = top.getY() - centre.getY();
					if (rise <= MAX_GROUND_RISE && rise >= -MAX_GROUND_DROP && standable(level, top, type)) {
						return top;
					}
				}
			}
		}
		return near(level, centre, type);
	}

	public static BlockPos near(ServerLevel level, BlockPos around, EntityType<?> type) {
		return near(level, around, type, null);
	}

	public static BlockPos near(ServerLevel level, BlockPos around, EntityType<?> type, BlockPos avoid) {
		for (int ring = 0; ring <= MAX_RING; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring
							|| !isLoaded(level, around.getX() + dx, around.getZ() + dz)) {
						continue;
					}
					BlockPos top = topAt(level, around.getX() + dx, around.getZ() + dz);
					if (avoid != null && top.getX() == avoid.getX() && top.getZ() == avoid.getZ()) {
						continue;
					}
					if (level.getBlockState(top.below()).isSolid()
						&& level.noCollision(type.getSpawnAABB(top.getX() + 0.5, top.getY(), top.getZ() + 0.5))) {
						return top;
					}
				}
			}
		}
		return topAt(level, around.getX(), around.getZ());
	}

	public static Optional<BlockPos> besideAtFeet(ServerLevel level, BlockPos feet, EntityType<?> type, BlockPos avoid) {
		AABB avoided = new AABB(avoid);
		for (int ring = 1; ring <= MAX_RING; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
						continue;
					}
					for (int dy : FEET_OFFSETS) {
						BlockPos spot = feet.offset(dx, dy, dz);
						AABB box = type.getSpawnAABB(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
						if (level.getBlockState(spot.below()).isSolid() && !box.intersects(avoided) && level.noCollision(box)) {
							return Optional.of(spot);
						}
					}
				}
			}
		}
		return Optional.empty();
	}

	public static Optional<BlockPos> withinReach(ServerLevel level, BlockPos target, EntityType<?> type, double reach) {
		int radius = (int) Math.ceil(reach);
		BlockPos best = null;
		double bestScore = Double.MAX_VALUE;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -radius; dy <= radius; dy++) {
					BlockPos spot = target.offset(dx, dy, dz);
					double distance = dx * dx + dy * dy + dz * dz;
					if (spot.equals(target) || distance > reach * reach || !standable(level, spot, type)) {
						continue;
					}
					double score = level.canSeeSky(spot) ? distance : distance + INDOOR_PENALTY;
					if (score < bestScore) {
						bestScore = score;
						best = spot;
					}
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static boolean standable(ServerLevel level, BlockPos spot, EntityType<?> type) {
		return level.getBlockState(spot.below()).isSolid()
			&& level.noCollision(type.getSpawnAABB(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5));
	}

	private static boolean isLoaded(ServerLevel level, int x, int z) {
		return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
	}

	private static BlockPos topAt(ServerLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}
}
