package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.ContainerLoot;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.PlantKind;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class SettlementDecorator {
	private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	private static final int MIN_CLEARANCE = 6;
	private static final int TREE_SCAN_HEIGHT = 20;
	private static final int TREE_FLOOD_RADIUS = 8;
	private static final int TREE_MAX_HEIGHT = 24;
	private static final int PLANNED_TREE_GUARD = 3;

	private SettlementDecorator() {
	}

	public static void decorate(WorldGenLevel level, ChunkAccess chunk, WorldPlan world) {
		for (SettlementPlan plan : world.touching(chunk.getPos())) {
			Map<Pos, String> blocks = PlanBlocks.blocks(plan, world.shapes(), chunk.getPos());
			clear(level, chunk.getPos(), plan, world);
			blocks.forEach((pos, block) -> level.setBlock(Positions.toBlockPos(pos), state(block), UPDATE));
			PlanBlocks.parts(plan, world.shapes())
				.forEach(part -> ContainerLoot.generate(level, chunk.getPos(), part.template(), part.origin()));
		}
	}

	static int topY(SettlementPlan plan, WorldPlan world) {
		int surfaceY = plan.site().surfaceY();
		int partTop = PlanBlocks.parts(plan, world.shapes()).stream()
			.mapToInt(part -> part.origin().y() + part.template().blocks().keySet().stream().mapToInt(Pos::y).max().orElse(0))
			.max().orElse(surfaceY);
		return Math.max(partTop, surfaceY + TREE_SCAN_HEIGHT);
	}

	private static BlockState state(String block) {
		return BlockStrings.parse(block).orElseThrow(() -> new IllegalStateException("unknown block " + block));
	}

	private static void clear(WorldGenLevel level, ChunkPos chunk, SettlementPlan plan, WorldPlan world) {
		int surfaceY = plan.site().surfaceY();
		PlanBlocks.streets(plan).forEach(street -> clear(level, chunk, street, surfaceY, plan));
		for (PlanBlocks.Part part : PlanBlocks.parts(plan, world.shapes())) {
			int top = part.template().blocks().keySet().stream().mapToInt(Pos::y).max().orElse(0);
			for (Pos column : part.template().footprint()) {
				clearColumn(level, chunk, part.origin().x() + column.x(), part.origin().z() + column.z(),
					surfaceY, Math.max(top, MIN_CLEARANCE), plan);
			}
		}
		for (Plant plant : plan.plants()) {
			if (chunk.contains(new BlockPos(plant.pos().x(), surfaceY, plant.pos().z()))) {
				clearTreeRange(level, chunk, plant.pos().x(), plant.pos().z(), surfaceY + 1, surfaceY + 10, plan);
			}
		}
		for (Pos lamp : plan.lamps()) {
			clearColumn(level, chunk, lamp.x(), lamp.z(), surfaceY, MIN_CLEARANCE, plan);
		}
	}

	private static void clear(WorldGenLevel level, ChunkPos chunk, Street street, int surfaceY, SettlementPlan plan) {
		for (int x = Math.max(street.minX(), chunk.getMinBlockX()); x <= Math.min(street.maxX(), chunk.getMaxBlockX()); x++) {
			for (int z = Math.max(street.minZ(), chunk.getMinBlockZ()); z <= Math.min(street.maxZ(), chunk.getMaxBlockZ()); z++) {
				clearColumn(level, chunk, x, z, surfaceY, MIN_CLEARANCE, plan);
			}
		}
	}

	private static void clearColumn(WorldGenLevel level, ChunkPos chunk, int x, int z, int surfaceY, int height,
			SettlementPlan plan) {
		if (!chunk.contains(new BlockPos(x, surfaceY, z))) {
			return;
		}
		for (int y = surfaceY + 1; y <= surfaceY + height; y++) {
			BlockPos pos = new BlockPos(x, y, z);
			BlockState existing = level.getBlockState(pos);
			if (isTreeBlock(existing)) {
				clearWholeTree(level, chunk, pos, surfaceY + 1, surfaceY + TREE_MAX_HEIGHT, plan);
			} else if (!existing.isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE);
			}
		}
		clearTreeRange(level, chunk, x, z, surfaceY + height + 1, surfaceY + Math.max(height + 4, TREE_SCAN_HEIGHT),
			plan);
	}

	private static void clearTreeRange(WorldGenLevel level, ChunkPos chunk, int x, int z, int fromY, int toY,
			SettlementPlan plan) {
		for (int y = fromY; y <= toY; y++) {
			BlockPos pos = new BlockPos(x, y, z);
			if (isTreeBlock(level.getBlockState(pos))) {
				clearWholeTree(level, chunk, pos, Math.min(fromY, pos.getY()), Math.max(toY, pos.getY() + 8), plan);
			}
		}
	}

	static void clearWholeTree(WorldGenLevel level, ChunkPos chunk, BlockPos start, int minY, int maxY,
			SettlementPlan plan) {
		if (!canClearTreeAt(chunk, start, plan)) {
			return;
		}
		Deque<BlockPos> queue = new ArrayDeque<>();
		Set<BlockPos> visited = new HashSet<>();
		queue.add(start);
		visited.add(start);
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			if (!isTreeBlock(level.getBlockState(pos))) {
				continue;
			}
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE);
			NeighbourShapes.settleAround(level, pos);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (dx == 0 && dy == 0 && dz == 0) {
							continue;
						}
						BlockPos next = pos.offset(dx, dy, dz);
						if (next.getY() < minY || next.getY() > maxY
								|| Math.abs(next.getX() - start.getX()) > TREE_FLOOD_RADIUS
								|| Math.abs(next.getZ() - start.getZ()) > TREE_FLOOD_RADIUS
								|| !canClearTreeAt(chunk, next, plan)
								|| !visited.add(next)) {
							continue;
						}
						if (isTreeBlock(level.getBlockState(next))) {
							queue.add(next);
						}
					}
				}
			}
		}
	}

	private static boolean canClearTreeAt(ChunkPos chunk, BlockPos pos, SettlementPlan plan) {
		if (Math.abs((pos.getX() >> 4) - chunk.x()) > 1 || Math.abs((pos.getZ() >> 4) - chunk.z()) > 1) {
			return false;
		}
		if (plan == null) {
			return true;
		}
		return plan.plants().stream().noneMatch(p -> p.kind() == PlantKind.TREE
			&& Math.abs(p.pos().x() - pos.getX()) <= PLANNED_TREE_GUARD
			&& Math.abs(p.pos().z() - pos.getZ()) <= PLANNED_TREE_GUARD);
	}

	static boolean isTreeBlock(BlockState state) {
		return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
	}
}
