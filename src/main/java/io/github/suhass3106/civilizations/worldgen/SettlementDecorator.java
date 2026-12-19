package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class SettlementDecorator {
	private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final int MIN_CLEARANCE = 6;

	private SettlementDecorator() {
	}

	public static void decorate(WorldGenLevel level, ChunkAccess chunk, WorldPlan world) {
		for (SettlementPlan plan : world.touching(chunk.getPos())) {
			Map<Pos, String> blocks = PlanBlocks.blocks(plan, world.shapes(), chunk.getPos());
			clear(level, chunk.getPos(), plan, world);
			blocks.forEach((pos, block) -> level.setBlock(Positions.toBlockPos(pos), state(block), UPDATE));
		}
	}

	private static BlockState state(String block) {
		return BlockStrings.parse(block).orElseThrow(() -> new IllegalStateException("unknown block " + block));
	}

	private static void clear(WorldGenLevel level, ChunkPos chunk, SettlementPlan plan, WorldPlan world) {
		int surfaceY = plan.site().surfaceY();
		PlanBlocks.streets(plan).forEach(street -> clear(level, chunk, street, surfaceY));
		for (PlanBlocks.Part part : PlanBlocks.parts(plan, world.shapes())) {
			int top = part.template().blocks().keySet().stream().mapToInt(Pos::y).max().orElse(0);
			for (Pos column : part.template().footprint()) {
				clearColumn(level, chunk, part.origin().x() + column.x(), part.origin().z() + column.z(),
					surfaceY, Math.max(top, MIN_CLEARANCE));
			}
		}
	}

	private static void clear(WorldGenLevel level, ChunkPos chunk, Street street, int surfaceY) {
		for (int x = Math.max(street.minX(), chunk.getMinBlockX()); x <= Math.min(street.maxX(), chunk.getMaxBlockX()); x++) {
			for (int z = Math.max(street.minZ(), chunk.getMinBlockZ()); z <= Math.min(street.maxZ(), chunk.getMaxBlockZ()); z++) {
				clearColumn(level, chunk, x, z, surfaceY, MIN_CLEARANCE);
			}
		}
	}

	private static void clearColumn(WorldGenLevel level, ChunkPos chunk, int x, int z, int surfaceY, int height) {
		if (!chunk.contains(new BlockPos(x, surfaceY, z))) {
			return;
		}
		for (int y = surfaceY + 1; y <= surfaceY + height; y++) {
			BlockPos pos = new BlockPos(x, y, z);
			if (!level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE);
			}
		}
	}
}
