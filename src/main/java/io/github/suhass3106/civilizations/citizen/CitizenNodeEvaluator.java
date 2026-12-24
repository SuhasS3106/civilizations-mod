package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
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
		if (opensGates() && context.getBlockState(pos).getBlock() instanceof FenceGateBlock) {
			return PathType.DOOR_WOOD_CLOSED;
		}
		PathType base = super.getPathType(context, x, y, z);
		if (base == PathType.OPEN && context.getBlockState(pos.below()).is(Blocks.SCAFFOLDING)) {
			return PathType.WALKABLE;
		}
		return base;
	}

	private boolean opensGates() {
		return mob instanceof CitizenEntity citizen && citizen.job() == Job.GUARD;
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
		int count = withoutDoorSides(neighbors, super.getNeighbors(neighbors, current), current);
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

	private int withoutDoorSides(Node[] neighbors, int count, Node current) {
		int kept = 0;
		for (int i = 0; i < count; i++) {
			Node next = neighbors[i];
			int dx = next.x - current.x;
			int dz = next.z - current.z;
			if (!crossesDoorSide(current.asBlockPos(), dx, dz) && !crossesDoorSide(next.asBlockPos(), dx, dz)) {
				neighbors[kept++] = next;
			}
		}
		return kept;
	}

	private boolean crossesDoorSide(BlockPos pos, int dx, int dz) {
		BlockState state = currentContext.getBlockState(pos);
		if (!(state.getBlock() instanceof DoorBlock)) {
			return false;
		}
		return state.getValue(DoorBlock.FACING).getAxis() == Direction.Axis.X ? dz != 0 : dx != 0;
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
