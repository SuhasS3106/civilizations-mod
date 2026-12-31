package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.world.LoadedLand;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class WayOut {
	private static final int RADIUS = 24;
	private static final int MAX_CELLS = 6000;
	private static final int MAX_DROP = 3;
	private static final int OPEN_COST = 20;
	private static final int ATTACHMENT_COST = 100;
	private static final int EXIT_DISTANCE = 1;
	private static final int EXIT_HEIGHT = 2;

	private record Step(BlockPos cell, int cost) {
	}

	private record Origin(BlockPos from, List<BlockPos> opened) {
	}

	private WayOut() {
	}

	public static List<BlockPos> blocksToOpen(ServerLevel level, BlockPos start, BlockPos exit) {
		Map<BlockPos, Integer> best = new HashMap<>();
		Map<BlockPos, Origin> origins = new HashMap<>();
		Set<BlockPos> done = new HashSet<>();
		PriorityQueue<Step> queue = new PriorityQueue<>(Comparator.comparingInt(Step::cost));
		int lowest = Math.min(start.getY(), exit.getY());
		best.put(start, 0);
		queue.add(new Step(start, 0));
		while (!queue.isEmpty() && done.size() < MAX_CELLS) {
			Step step = queue.poll();
			if (!done.add(step.cell())) {
				continue;
			}
			if (atExit(step.cell(), exit)) {
				return route(step.cell(), origins);
			}
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				for (int rise = 1; rise >= -MAX_DROP; rise--) {
					BlockPos next = step.cell().relative(direction).above(rise);
					if (!done.contains(next) && next.getY() >= lowest && inRange(level, start, next)
							&& hasFloor(level, next)) {
						visit(level, step, next, best, origins, queue);
					}
				}
			}
		}
		return List.of();
	}

	private static void visit(ServerLevel level, Step from, BlockPos next, Map<BlockPos, Integer> best,
			Map<BlockPos, Origin> origins, PriorityQueue<Step> queue) {
		List<BlockPos> needed = new ArrayList<>();
		if (next.getY() > from.cell().getY()) {
			needed.add(from.cell().above(2));
		}
		int top = Math.max(next.getY(), from.cell().getY()) + 1;
		for (int y = top; y >= next.getY(); y--) {
			needed.add(next.atY(y));
		}
		List<BlockPos> opened = new ArrayList<>();
		int cost = from.cost() + 1;
		for (BlockPos cell : needed) {
			BlockState state = level.getBlockState(cell);
			if (TrapGuard.passable(level, cell, state)) {
				continue;
			}
			if (!canOpen(level, cell, state)) {
				return;
			}
			opened.add(cell);
			cost += OPEN_COST + (holdsAttachment(level, cell) ? ATTACHMENT_COST : 0);
		}
		if (cost < best.getOrDefault(next, Integer.MAX_VALUE)) {
			best.put(next, cost);
			origins.put(next, new Origin(from.cell(), opened));
			queue.add(new Step(next, cost));
		}
	}

	private static List<BlockPos> route(BlockPos end, Map<BlockPos, Origin> origins) {
		List<BlockPos> blocks = new ArrayList<>();
		for (Origin origin = origins.get(end); origin != null; origin = origins.get(origin.from())) {
			blocks.addAll(0, origin.opened());
		}
		return blocks;
	}

	private static boolean atExit(BlockPos cell, BlockPos exit) {
		return Math.abs(cell.getX() - exit.getX()) <= EXIT_DISTANCE
			&& Math.abs(cell.getZ() - exit.getZ()) <= EXIT_DISTANCE
			&& Math.abs(cell.getY() - exit.getY()) <= EXIT_HEIGHT;
	}

	private static boolean inRange(ServerLevel level, BlockPos start, BlockPos cell) {
		return Math.abs(cell.getX() - start.getX()) <= RADIUS && Math.abs(cell.getZ() - start.getZ()) <= RADIUS
			&& level.isInsideBuildHeight(cell)
			&& LoadedLand.isLoaded(level, cell);
	}

	private static boolean hasFloor(ServerLevel level, BlockPos cell) {
		BlockPos below = cell.below();
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	private static boolean canOpen(ServerLevel level, BlockPos pos, BlockState state) {
		return state.getDestroySpeed(level, pos) >= 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty();
	}

	private static boolean holdsAttachment(ServerLevel level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			if (level.getBlockState(pos.relative(direction)).is(WorldTerrain.ATTACHMENT)) {
				return true;
			}
		}
		return false;
	}
}
