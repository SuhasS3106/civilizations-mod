package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.Part;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class RoadDecorator {
	private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final int CLEARANCE = 5;

	private RoadDecorator() {
	}

	public static void decorate(WorldGenLevel level, ChunkAccess chunk, WorldPlan world) {
		Set<BlockPos> rails = world.roadColumns(chunk.getPos(), 1).stream()
			.filter(column -> column.part() == Part.RAIL).map(RoadDecorator::position).collect(Collectors.toSet());
		for (RoadColumn column : world.roadColumns(chunk.getPos(), 0)) {
			BlockPos pos = position(column);
			if (column.part() == Part.TUNNEL_WALL) {
				sealWall(level, pos);
				continue;
			}
			level.setBlock(pos, surface(world, column), UPDATE);
			clear(level, chunk.getPos(), pos);
			if (column.tunnel()) {
				seal(level, pos.above(CLEARANCE + 1));
			}
			if (column.part() == Part.TUNNEL_LAMP) {
				hangLamp(level, pos.above(CLEARANCE));
			}
			if (column.part() == Part.RAIL) {
				level.setBlock(pos.above(), fence(pos, rails), UPDATE);
			}
			if (column.part() == Part.PILLAR) {
				pillar(level, pos.below());
			}
		}
	}

	static int topY(RoadColumn column) {
		return column.y() + CLEARANCE + 1;
	}

	static BlockPos position(RoadColumn column) {
		return new BlockPos(column.x(), column.y(), column.z());
	}

	private static BlockState fence(BlockPos pos, Set<BlockPos> rails) {
		return Blocks.OAK_FENCE.defaultBlockState()
			.setValue(CrossCollisionBlock.NORTH, rails.contains(pos.north()))
			.setValue(CrossCollisionBlock.EAST, rails.contains(pos.east()))
			.setValue(CrossCollisionBlock.SOUTH, rails.contains(pos.south()))
			.setValue(CrossCollisionBlock.WEST, rails.contains(pos.west()));
	}

	private static BlockState surface(WorldPlan world, RoadColumn column) {
		if (column.bridge()) {
			return Blocks.OAK_PLANKS.defaultBlockState();
		}
		return BlockStrings.parse(PlantPalette.of(world.sampler().biome(column.x(), column.z())).street()).orElseThrow();
	}

	private static void clear(WorldGenLevel level, ChunkPos chunk, BlockPos surface) {
		for (int dy = 1; dy <= CLEARANCE; dy++) {
			BlockPos pos = surface.above(dy);
			BlockState state = level.getBlockState(pos);
			if (SettlementDecorator.isTreeBlock(state)) {
				SettlementDecorator.clearWholeTree(level, chunk, pos, surface.getY() + 1, surface.getY() + 20, null);
			} else if (!state.isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE);
			}
		}
	}

	private static void sealWall(WorldGenLevel level, BlockPos floor) {
		for (int dy = -1; dy <= CLEARANCE + 2; dy++) {
			seal(level, floor.above(dy));
		}
	}

	private static void seal(WorldGenLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!state.getFluidState().isEmpty() || state.getBlock() instanceof FallingBlock) {
			level.setBlock(pos, Blocks.STONE.defaultBlockState(), UPDATE);
		}
	}

	private static void hangLamp(WorldGenLevel level, BlockPos pos) {
		if (!level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)) {
			level.setBlock(pos.above(), Blocks.STONE.defaultBlockState(), UPDATE);
		}
		level.setBlock(pos, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), UPDATE);
	}

	private static void pillar(WorldGenLevel level, BlockPos top) {
		BlockPos.MutableBlockPos pos = top.mutable();
		while (pos.getY() > level.getMinY() && level.getBlockState(pos).canBeReplaced()) {
			level.setBlock(pos, Blocks.OAK_LOG.defaultBlockState(), UPDATE);
			pos.move(0, -1, 0);
		}
	}
}
