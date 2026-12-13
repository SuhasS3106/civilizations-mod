package io.github.suhass3106.civilizations.citizen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

public final class CitizenNodeEvaluator extends WalkNodeEvaluator {
	@Override
	public Node getStart() {
		BlockPos feet = mob.blockPosition();
		if (isScaffolding(feet) || isScaffolding(feet.below())) {
			return getStartNode(feet);
		}
		return super.getStart();
	}

	@Override
	public PathType getPathType(PathfindingContext context, int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (context.getBlockState(pos).is(Blocks.SCAFFOLDING)) {
			PathType above = super.getPathType(context, x, y + 1, z);
			if (above != PathType.BLOCKED && mob != null && mob.getPathfindingMalus(above) >= 0.0F) {
				return PathType.WALKABLE;
			}
			return PathType.WALKABLE;
		}
		PathType base = super.getPathType(context, x, y, z);
		if (base == PathType.OPEN && context.getBlockState(pos.below()).is(Blocks.SCAFFOLDING)) {
			return PathType.WALKABLE;
		}
		return base;
	}

	@Override
	protected double getFloorLevel(BlockPos pos) {
		if (isScaffolding(pos) || isScaffolding(pos.below())) {
			return pos.getY();
		}
		return super.getFloorLevel(pos);
	}

	@Override
	public int getNeighbors(Node[] neighbors, Node current) {
		int count = super.getNeighbors(neighbors, current);
		BlockPos pos = current.asBlockPos();
		if (isScaffolding(pos) && count < neighbors.length) {
			count = tryAddVertical(neighbors, count, pos.above(), true);
		}
		if (pos.getY() - 1 >= currentContext.level().getMinY() && isScaffolding(pos.below())
				&& count < neighbors.length) {
			count = tryAddVertical(neighbors, count, pos.below(), false);
		}
		return count;
	}

	private int tryAddVertical(Node[] neighbors, int count, BlockPos target, boolean up) {
		if (up && (!isPassableForClimb(target) || !isPassableForClimb(target.above()))) {
			return count;
		}
		if (!up && !isPassableForClimb(target)) {
			return count;
		}
		PathType type = getCachedPathType(target.getX(), target.getY(), target.getZ());
		float malus = mob.getPathfindingMalus(type);
		if (type == PathType.BLOCKED || malus < 0.0F) {
			return count;
		}
		Node node = getNode(target.getX(), target.getY(), target.getZ());
		if (node.closed || contains(neighbors, count, node)) {
			return count;
		}
		node.type = type;
		node.costMalus = Math.max(node.costMalus, malus);
		neighbors[count++] = node;
		return count;
	}

	private boolean isPassableForClimb(BlockPos pos) {
		if (isScaffolding(pos)) {
			return true;
		}
		PathType type = currentContext.getPathTypeFromState(pos.getX(), pos.getY(), pos.getZ());
		return type != PathType.BLOCKED && type != PathType.FENCE && type != PathType.LAVA;
	}

	private boolean isScaffolding(BlockPos pos) {
		return currentContext != null && currentContext.getBlockState(pos).is(Blocks.SCAFFOLDING);
	}

	private static boolean contains(Node[] neighbors, int count, Node target) {
		for (int i = 0; i < count; i++) {
			if (neighbors[i] == target) {
				return true;
			}
		}
		return false;
	}
}
