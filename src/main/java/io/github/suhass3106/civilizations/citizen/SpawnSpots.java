package io.github.suhass3106.civilizations.citizen;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class SpawnSpots {
	private static final int MAX_RING = 4;
	private static final int[] FEET_OFFSETS = {0, 1, -1};

	private SpawnSpots() {
	}

	public static BlockPos near(ServerLevel level, BlockPos around, EntityType<?> type) {
		return near(level, around, type, null);
	}

	public static BlockPos near(ServerLevel level, BlockPos around, EntityType<?> type, BlockPos avoid) {
		for (int ring = 0; ring <= MAX_RING; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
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

	private static BlockPos topAt(ServerLevel level, int x, int z) {
		return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
	}
}
