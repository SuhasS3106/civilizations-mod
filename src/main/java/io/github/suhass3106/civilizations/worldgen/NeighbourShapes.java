package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class NeighbourShapes {
	private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private NeighbourShapes() {
	}

	public static void settle(WorldGenLevel level, ChunkAccess chunk, WorldPlan world) {
		ChunkPos at = chunk.getPos();
		List<SettlementPlan> plans = world.touching(at);
		List<RoadColumn> roads = world.roadColumns(at, 0);
		if (plans.isEmpty() && roads.isEmpty()) {
			return;
		}
		int fromY = Integer.MAX_VALUE;
		int toY = Integer.MIN_VALUE;
		for (SettlementPlan plan : plans) {
			fromY = Math.min(fromY, plan.site().surfaceY());
			toY = Math.max(toY, SettlementDecorator.topY(plan, world));
		}
		for (RoadColumn road : roads) {
			fromY = Math.min(fromY, road.y() - 1);
			toY = Math.max(toY, RoadDecorator.topY(road));
		}
		settle(level, at, fromY, toY);
	}

	private static void settle(WorldGenLevel level, ChunkPos chunk, int fromY, int toY) {
		int minX = chunk.getMinBlockX() - 1;
		int maxX = chunk.getMaxBlockX() + 1;
		int minZ = chunk.getMinBlockZ() - 1;
		int maxZ = chunk.getMaxBlockZ() + 1;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = toY; y >= fromY; y--) {
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					boolean corner = (x == minX || x == maxX) && (z == minZ || z == maxZ);
					if (!corner) {
						settle(level, pos.set(x, y, z));
					}
				}
			}
		}
	}

	static void settleAround(WorldGenLevel level, BlockPos removed) {
		for (Direction side : Direction.values()) {
			BlockPos beside = removed.relative(side);
			if (!SettlementDecorator.isTreeBlock(level.getBlockState(beside))) {
				settle(level, beside);
			}
		}
	}

	private static void settle(WorldGenLevel level, BlockPos pos) {
		BlockState current = level.getBlockState(pos);
		BlockState shaped = shaped(current, level, pos);
		if (shaped != current) {
			level.setBlock(pos, shaped, UPDATE);
		}
	}

	static BlockState shaped(BlockState state, LevelAccessor level, BlockPos pos) {
		if (state.isAir()) {
			return state;
		}
		BlockState shaped = Block.updateFromNeighbourShapes(state, level, pos);
		return shaped.isAir() ? state : shaped;
	}
}
