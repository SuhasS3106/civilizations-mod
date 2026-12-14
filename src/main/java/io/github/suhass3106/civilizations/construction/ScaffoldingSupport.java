package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

public final class ScaffoldingSupport {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS;
	private static final int MAX_SCAN_DOWN = 48;
	private static final int MAX_COLUMN_RING = 4;

	public record PlacementTarget(int x, int z, int baseY, int topBlockY, boolean horizontal) {
		public BlockPos basePos() {
			return new BlockPos(x, baseY, z);
		}
	}

	private ScaffoldingSupport() {
	}

	public static boolean reachesTarget(Path path, double targetX, double targetY, double targetZ, double reach) {
		if (path == null || path.getNodeCount() == 0) {
			return false;
		}
		Node end = path.getEndNode();
		if (end == null) {
			return false;
		}
		double dx = end.x + 0.5 - targetX;
		double dy = end.y - targetY;
		double dz = end.z + 0.5 - targetZ;
		return dx * dx + dy * dy + dz * dz <= reach * reach;
	}

	public static Optional<PlacementTarget> nextPlacement(ServerLevel level, CitizenEntity body, Village village,
			BlockPos target, double reach) {
		Set<Pos> futureWork = new HashSet<>();
		for (WorkItem item : village.backlog) {
			futureWork.add(item.pos());
		}
		Set<Pos> buildingColumns = footprintColumns(village);
		Set<Pos> existingColumns = scaffoldingColumns(village.scaffolding);
		Optional<PlacementTarget> tower = findTowerPlacement(
			level, body, target, reach, futureWork, buildingColumns, existingColumns);
		if (tower.isPresent()) {
			return tower;
		}
		return findHorizontalExtension(level, body, target, reach, futureWork, buildingColumns);
	}

	private static Set<Pos> footprintColumns(Village village) {
		Set<Pos> columns = new HashSet<>();
		for (Building b : village.buildings) {
			for (Pos p : b.footprint()) {
				columns.add(new Pos(p.x(), 0, p.z()));
			}
		}
		for (ConstructionJob job : village.constructionQueue) {
			for (Pos p : job.target.footprint()) {
				columns.add(new Pos(p.x(), 0, p.z()));
			}
		}
		return columns;
	}

	private static Set<Pos> scaffoldingColumns(Set<Pos> scaffolding) {
		Set<Pos> columns = new HashSet<>();
		for (Pos p : scaffolding) {
			columns.add(new Pos(p.x(), 0, p.z()));
		}
		return columns;
	}

	private static Optional<PlacementTarget> findTowerPlacement(ServerLevel level, CitizenEntity body, BlockPos target,
			double reach, Set<Pos> futureWork, Set<Pos> buildingColumns, Set<Pos> existingColumns) {
		List<ColumnCandidate> candidates = collectCandidates(
			level, body, target, futureWork, buildingColumns, existingColumns);
		int[] standOffsets = {0, -1, -2, 1};
		for (ColumnCandidate candidate : candidates) {
			for (int dy : standOffsets) {
				int standY = target.getY() + dy;
				if (standY <= level.getMinY() + 1) {
					continue;
				}
				double distSqr = distanceSqr(candidate.x + 0.5, standY, candidate.z + 0.5,
					target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
				if (distSqr > reach * reach) {
					continue;
				}
				int topBlockY = standY - 1;
				Optional<PlacementTarget> next = checkColumn(level, body, candidate.x, candidate.z, topBlockY, reach);
				if (next.isPresent()) {
					return next;
				}
			}
		}
		return Optional.empty();
	}

	private static Optional<PlacementTarget> checkColumn(ServerLevel level, CitizenEntity body, int sx, int sz,
			int topBlockY, double reach) {
		BlockPos topStand = new BlockPos(sx, topBlockY + 1, sz);
		if (!isPassableTop(level, topStand) || !isPassableTop(level, topStand.above())) {
			return Optional.empty();
		}
		int minY = Math.max(level.getMinY() + 1, topBlockY - MAX_SCAN_DOWN);
		int baseSupportY = Integer.MIN_VALUE;
		for (int y = topBlockY; y >= minY; y--) {
			BlockPos pos = new BlockPos(sx, y, sz);
			BlockState state = level.getBlockState(pos);
			if (state.is(Blocks.SCAFFOLDING) || isReplaceable(state)) {
				continue;
			}
			if (y < topBlockY && isSturdyBase(level, pos, state)) {
				baseSupportY = y;
				break;
			}
			return Optional.empty();
		}
		if (baseSupportY == Integer.MIN_VALUE) {
			return Optional.empty();
		}
		int baseY = baseSupportY + 1;
		boolean hasMissing = false;
		for (int y = baseY; y <= topBlockY; y++) {
			BlockPos pos = new BlockPos(sx, y, sz);
			if (!level.getBlockState(pos).is(Blocks.SCAFFOLDING)) {
				if (y == baseY && ScaffoldingBlock.getDistance(level, pos) >= ScaffoldingBlock.STABILITY_MAX_DISTANCE) {
					return Optional.empty();
				}
				if (y > baseY && level.getBlockState(pos.below()).is(Blocks.SCAFFOLDING)
						&& ScaffoldingBlock.getDistance(level, pos) >= ScaffoldingBlock.STABILITY_MAX_DISTANCE) {
					return Optional.empty();
				}
				hasMissing = true;
				break;
			}
		}
		if (!hasMissing) {
			return Optional.empty();
		}
		BlockPos basePos = new BlockPos(sx, baseY, sz);
		if (!canReachSpot(body, basePos, reach)) {
			return Optional.empty();
		}
		return Optional.of(new PlacementTarget(sx, sz, baseY, topBlockY, false));
	}

	public static Optional<BlockPos> nextBlockInColumn(ServerLevel level, PlacementTarget column) {
		if (column.horizontal()) {
			BlockPos pos = column.basePos();
			return level.getBlockState(pos).is(Blocks.SCAFFOLDING) ? Optional.empty() : Optional.of(pos);
		}
		for (int y = column.baseY(); y <= column.topBlockY(); y++) {
			BlockPos pos = new BlockPos(column.x(), y, column.z());
			if (!level.getBlockState(pos).is(Blocks.SCAFFOLDING)) {
				return Optional.of(pos);
			}
		}
		return Optional.empty();
	}

	public static boolean canPlaceInColumn(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.SCAFFOLDING)) {
			return true;
		}
		if (!isReplaceable(state)) {
			return false;
		}
		BlockState below = level.getBlockState(pos.below());
		if (!below.is(Blocks.SCAFFOLDING) && below.getBlock() instanceof CarpetBlock) {
			return false;
		}
		return ScaffoldingBlock.getDistance(level, pos) < ScaffoldingBlock.STABILITY_MAX_DISTANCE;
	}

	private static Optional<PlacementTarget> findHorizontalExtension(ServerLevel level, CitizenEntity body,
			BlockPos target, double reach, Set<Pos> futureWork, Set<Pos> buildingColumns) {
		int[] yOffsets = {-1, -2, 0};
		BlockPos best = null;
		double bestScore = Double.MAX_VALUE;
		int maxRadius = ScaffoldingBlock.STABILITY_MAX_DISTANCE;
		for (int dy : yOffsets) {
			int y = target.getY() + dy;
			if (y <= level.getMinY() + 1) {
				continue;
			}
			for (int dx = -maxRadius; dx <= maxRadius; dx++) {
				for (int dz = -maxRadius; dz <= maxRadius; dz++) {
					BlockPos pos = new BlockPos(target.getX() + dx, y, target.getZ() + dz);
					BlockState state = level.getBlockState(pos);
					if (state.is(Blocks.SCAFFOLDING) || !isReplaceable(state)) {
						continue;
					}
					if (!isPassableTop(level, pos.above()) || !isPassableTop(level, pos.above(2))) {
						continue;
					}
					int dist = ScaffoldingBlock.getDistance(level, pos);
					if (dist >= ScaffoldingBlock.STABILITY_MAX_DISTANCE) {
						continue;
					}
					if (!hasWalkableApproachForBridge(level, body, pos, reach)) {
						continue;
					}
					double targetDistSqr = distanceSqr(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
						target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
					boolean interior = futureWork.contains(Positions.toPos(pos))
						|| buildingColumns.contains(new Pos(pos.getX(), 0, pos.getZ()));
					double score = targetDistSqr + (interior ? 1000.0 : 0.0);
					if (score < bestScore) {
						bestScore = score;
						best = pos;
					}
				}
			}
		}
		return Optional.ofNullable(best).map(p -> new PlacementTarget(p.getX(), p.getZ(), p.getY(), p.getY(), true));
	}

	private static boolean hasWalkableApproachForBridge(ServerLevel level, CitizenEntity body, BlockPos pos,
			double reach) {
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos neighbor = pos.relative(dir);
			if (level.getBlockState(neighbor).is(Blocks.SCAFFOLDING) && canReachSpot(body, neighbor.above(), reach)) {
				return true;
			}
		}
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
			&& canReachSpot(body, pos, reach);
	}

	private static boolean canReachSpot(CitizenEntity body, BlockPos spot, double reach) {
		if (body.distanceToSqr(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5) <= reach * reach) {
			return true;
		}
		Path path = body.getNavigation().createPath(spot, 1);
		return reachesTarget(path, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, reach);
	}

	public static BlockPos approachForPlacement(ServerLevel level, BlockPos placePos) {
		BlockPos below = placePos.below();
		if (level.getBlockState(below).is(Blocks.SCAFFOLDING)) {
			return placePos;
		}
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos neighbor = placePos.relative(dir);
			if (level.getBlockState(neighbor).is(Blocks.SCAFFOLDING)) {
				return neighbor.above();
			}
		}
		return placePos;
	}

	public static boolean placeScaffolding(ServerLevel level, Village village, BlockPos pos) {
		BlockState current = level.getBlockState(pos);
		if (current.is(Blocks.SCAFFOLDING)) {
			village.scaffolding.add(Positions.toPos(pos));
			return true;
		}
		if (!isReplaceable(current)) {
			return false;
		}
		BlockState below = level.getBlockState(pos.below());
		if (!below.is(Blocks.SCAFFOLDING) && below.getBlock() instanceof CarpetBlock) {
			return false;
		}
		int dist = ScaffoldingBlock.getDistance(level, pos);
		if (dist >= ScaffoldingBlock.STABILITY_MAX_DISTANCE) {
			return false;
		}
		boolean bottom = dist > 0 && !below.is(Blocks.SCAFFOLDING);
		BlockState state = Blocks.SCAFFOLDING.defaultBlockState()
			.setValue(ScaffoldingBlock.DISTANCE, dist)
			.setValue(ScaffoldingBlock.BOTTOM, bottom);
		level.setBlock(pos, state, SET_FLAGS);
		village.scaffolding.add(Positions.toPos(pos));
		NearPacer.show(level, pos, state, true);
		return true;
	}

	public static boolean removeScaffolding(ServerLevel level, Village village, Pos pos, boolean showEffects) {
		BlockPos blockPos = Positions.toBlockPos(pos);
		if (level.getChunkSource().getChunkNow(blockPos.getX() >> 4, blockPos.getZ() >> 4) == null) {
			return false;
		}
		BlockState state = level.getBlockState(blockPos);
		if (state.is(Blocks.SCAFFOLDING)) {
			level.setBlock(blockPos, Blocks.AIR.defaultBlockState(), SET_FLAGS);
			if (showEffects) {
				NearPacer.show(level, blockPos, state, false);
			}
		}
		village.scaffolding.remove(pos);
		return true;
	}

	public static List<Pos> sortedForTeardown(ServerLevel level, Set<Pos> scaffolding) {
		List<Pos> list = new ArrayList<>(scaffolding);
		list.sort(Comparator.comparingInt((Pos p) -> -p.y())
			.thenComparingInt(p -> -scaffoldingDistance(level, p))
			.thenComparingInt(Pos::x)
			.thenComparingInt(Pos::z));
		return list;
	}

	private static int scaffoldingDistance(ServerLevel level, Pos pos) {
		BlockPos blockPos = Positions.toBlockPos(pos);
		if (level.getChunkSource().getChunkNow(blockPos.getX() >> 4, blockPos.getZ() >> 4) == null) {
			return 0;
		}
		BlockState state = level.getBlockState(blockPos);
		if (!state.is(Blocks.SCAFFOLDING)) {
			return 0;
		}
		return state.getValue(ScaffoldingBlock.DISTANCE);
	}

	public static boolean isTouchingScaffolding(ServerLevel level, CitizenEntity body) {
		BlockPos feet = body.blockPosition();
		return level.getBlockState(feet).is(Blocks.SCAFFOLDING)
			|| level.getBlockState(feet.below()).is(Blocks.SCAFFOLDING);
	}

	public static int lowestBaseY(Set<Pos> scaffolding) {
		int min = Integer.MAX_VALUE;
		for (Pos p : scaffolding) {
			if (p.y() < min) {
				min = p.y();
			}
		}
		return min;
	}

	public static int columnBaseY(Set<Pos> scaffolding, int x, int z) {
		int min = Integer.MAX_VALUE;
		for (Pos p : scaffolding) {
			if (p.x() == x && p.z() == z && p.y() < min) {
				min = p.y();
			}
		}
		return min;
	}

	public static BlockPos columnBase(ServerLevel level, BlockPos pos) {
		BlockPos.MutableBlockPos cursor = pos.mutable();
		int steps = 0;
		while (steps++ < ScaffoldingBlock.STABILITY_MAX_DISTANCE * 2
				&& level.getBlockState(cursor).is(Blocks.SCAFFOLDING)) {
			if (level.getBlockState(cursor.below()).is(Blocks.SCAFFOLDING)) {
				cursor.move(Direction.DOWN);
				continue;
			}
			int dist = level.getBlockState(cursor).getValue(ScaffoldingBlock.DISTANCE);
			if (dist <= 0) {
				break;
			}
			Direction towardsSupport = null;
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos neighbor = cursor.relative(dir);
				BlockState neighborState = level.getBlockState(neighbor);
				if (neighborState.is(Blocks.SCAFFOLDING)
						&& neighborState.getValue(ScaffoldingBlock.DISTANCE) < dist) {
					towardsSupport = dir;
					break;
				}
			}
			if (towardsSupport == null) {
				break;
			}
			cursor.move(towardsSupport);
		}
		while (cursor.getY() > level.getMinY() && level.getBlockState(cursor.below()).is(Blocks.SCAFFOLDING)) {
			cursor.move(Direction.DOWN);
		}
		return cursor.immutable();
	}

	public static Optional<BlockPos> nearestGroundSpot(ServerLevel level, CitizenEntity body, Set<Pos> scaffolding) {
		int minY = lowestBaseY(scaffolding);
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (Pos p : scaffolding) {
			if (p.y() > minY + 1) {
				continue;
			}
			BlockPos blockPos = Positions.toBlockPos(p);
			if (level.getChunkSource().getChunkNow(blockPos.getX() >> 4, blockPos.getZ() >> 4) == null) {
				continue;
			}
			if (level.getBlockState(blockPos.below()).is(Blocks.SCAFFOLDING)) {
				continue;
			}
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos beside = blockPos.relative(dir);
				if (isWalkableGroundSpot(level, beside)) {
					double d = body.distanceToSqr(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
					if (d < bestDist && reachesTarget(body.getNavigation().createPath(beside, 1),
							beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5, 1.5)) {
						bestDist = d;
						best = beside;
					}
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static boolean isWalkableGroundSpot(ServerLevel level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		if (below.is(Blocks.SCAFFOLDING) || !isSturdyBase(level, pos.below(), below)) {
			return false;
		}
		return isPassableTop(level, pos) && isPassableTop(level, pos.above())
			&& !level.getBlockState(pos).is(Blocks.SCAFFOLDING);
	}

	private static List<ColumnCandidate> collectCandidates(ServerLevel level, CitizenEntity body, BlockPos target,
			Set<Pos> futureWork, Set<Pos> buildingColumns, Set<Pos> existingColumns) {
		List<ColumnCandidate> candidates = new ArrayList<>();
		for (int dx = -MAX_COLUMN_RING; dx <= MAX_COLUMN_RING; dx++) {
			for (int dz = -MAX_COLUMN_RING; dz <= MAX_COLUMN_RING; dz++) {
				int x = target.getX() + dx;
				int z = target.getZ() + dz;
				boolean existing = existingColumns.contains(new Pos(x, 0, z));
				boolean interior = overlapsColumn(futureWork, x, z, target.getY())
					|| buildingColumns.contains(new Pos(x, 0, z))
					|| hasCarpetInColumn(level, x, z, target.getY());
				double targetDist = dx * dx + dz * dz;
				double bodyDist = body.distanceToSqr(x + 0.5, body.getY(), z + 0.5);
				candidates.add(new ColumnCandidate(x, z, existing, interior, targetDist, bodyDist));
			}
		}
		candidates.sort(Comparator.comparing((ColumnCandidate c) -> !c.existing)
			.thenComparing(c -> c.interior)
			.thenComparingDouble(c -> c.targetDist)
			.thenComparingDouble(c -> c.bodyDist));
		return candidates;
	}

	private static boolean hasCarpetInColumn(ServerLevel level, int x, int z, int maxY) {
		int minY = Math.max(level.getMinY() + 1, maxY - MAX_SCAN_DOWN);
		for (int y = maxY; y >= minY; y--) {
			BlockState state = level.getBlockState(new BlockPos(x, y, z));
			if (state.getBlock() instanceof CarpetBlock) {
				return true;
			}
			if (!state.is(Blocks.SCAFFOLDING) && !isReplaceable(state)) {
				return false;
			}
		}
		return false;
	}

	private static boolean overlapsColumn(Set<Pos> futureWork, int x, int z, int maxY) {
		for (Pos p : futureWork) {
			if (p.x() == x && p.z() == z && p.y() <= maxY) {
				return true;
			}
		}
		return false;
	}

	private static boolean isSturdyBase(ServerLevel level, BlockPos pos, BlockState state) {
		return !(state.getBlock() instanceof CarpetBlock) && state.isFaceSturdy(level, pos, Direction.UP);
	}

	private static boolean isPassableTop(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.SCAFFOLDING) || state.isAir() || state.getCollisionShape(level, pos).isEmpty();
	}

	private static boolean isReplaceable(BlockState state) {
		return !(state.getBlock() instanceof CarpetBlock)
			&& (state.isAir() || (state.canBeReplaced() && state.getFluidState().isEmpty()));
	}

	private static double distanceSqr(double x1, double y1, double z1, double x2, double y2, double z2) {
		double dx = x1 - x2;
		double dy = y1 - y2;
		double dz = z1 - z2;
		return dx * dx + dy * dy + dz * dz;
	}

	private record ColumnCandidate(int x, int z, boolean existing, boolean interior, double targetDist, double bodyDist) {
	}
}
