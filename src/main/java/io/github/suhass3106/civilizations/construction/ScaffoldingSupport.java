package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

public final class ScaffoldingSupport {
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS;
	private static final int MAX_SCAN_DOWN = 48;
	private static final int MAX_COLUMN_RING = 4;
	private static final double OCCUPANCY_SCAN_RADIUS = 8.0;
	private static final int ESCAPE_RADIUS = 12;
	private static final double TEARDOWN_HOLD_RADIUS = 8.0;
	private static final int MAX_ESCAPE_NODES = 6000;
	private static final int MAX_REGION_STANDS = 800;
	private static final int ROOF_SCAN_ABOVE_TARGET = 4;
	public static final double BRIDGE_REACH_MARGIN = 0.5;
	private static final double STAND_MARGIN = 0.4;

	public record EscapeStep(BlockPos place, BlockPos stand) {
	}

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
			BlockPos target, double reach, double eyeReach, Set<Pos> plannedColumns, Set<Pos> occupiedColumns) {
		ScaffoldPlan plan = ScaffoldPlan.current(level.getGameTime(), village, reach);
		Set<Pos> existingColumns = towerColumns(level, village.scaffolding);
		existingColumns.addAll(plannedColumns);
		Optional<PlacementTarget> tower = findTowerPlacement(
			level, body, target, reach, eyeReach - STAND_MARGIN, plan, existingColumns, occupiedColumns);
		if (tower.isPresent()) {
			return tower;
		}
		return RoofAccess.tower(level, body, target, eyeReach - STAND_MARGIN, plan, occupiedColumns)
			.or(() -> findHorizontalExtension(level, body, target, reach, eyeReach - STAND_MARGIN, plan));
	}

	public static Set<Pos> retired(ServerLevel level, Village village, double reach) {
		return ScaffoldPlan.current(level.getGameTime(), village, reach).retired(village.scaffolding);
	}

	public static boolean standsAboveBuilding(ServerLevel level, Village village, double reach, CitizenEntity body) {
		return ScaffoldPlan.current(level.getGameTime(), village, reach)
			.aboveBuilding(body.getBlockX(), body.getBlockZ(), body.getBlockY());
	}

	public static boolean standsAboveBuildingNear(ServerLevel level, Village village, double reach,
			CitizenEntity body, Set<Pos> scaffolding) {
		return standsAboveBuilding(level, village, reach, body) && near(body, scaffolding, TEARDOWN_HOLD_RADIUS);
	}

	private static boolean near(CitizenEntity body, Set<Pos> cells, double radius) {
		for (Pos p : cells) {
			double dx = body.getX() - (p.x() + 0.5);
			double dz = body.getZ() - (p.z() + 0.5);
			if (dx * dx + dz * dz <= radius * radius) {
				return true;
			}
		}
		return false;
	}

	public static Set<Pos> occupiedColumns(ServerLevel level, Village village, CitizenEntity self) {
		Set<Pos> columns = new HashSet<>();
		for (Pos p : village.scaffolding) {
			columns.add(new Pos(p.x(), 0, p.z()));
		}
		Set<Pos> occupied = new HashSet<>();
		if (columns.isEmpty()) {
			return occupied;
		}
		AABB area = self.getBoundingBox().inflate(OCCUPANCY_SCAN_RADIUS);
		for (CitizenEntity other : level.getEntitiesOfClass(CitizenEntity.class, area,
				o -> o != self && o.isAlive())) {
			Pos column = new Pos(other.getBlockX(), 0, other.getBlockZ());
			if (columns.contains(column) && (isUpOnScaffolding(level, other)
					|| level.getBlockState(other.blockPosition()).is(Blocks.SCAFFOLDING))) {
				occupied.add(column);
			}
		}
		return occupied;
	}

	private static Set<Pos> towerColumns(ServerLevel level, Set<Pos> scaffolding) {
		Set<Pos> columns = new HashSet<>();
		for (Pos p : scaffolding) {
			BlockPos below = Positions.toBlockPos(p).below();
			if (!isLoaded(level, below)) {
				continue;
			}
			BlockState belowState = level.getBlockState(below);
			if (!belowState.is(Blocks.SCAFFOLDING) && isSturdyBase(level, below, belowState)) {
				columns.add(new Pos(p.x(), 0, p.z()));
			}
		}
		return columns;
	}

	private static Optional<PlacementTarget> findTowerPlacement(ServerLevel level, CitizenEntity body, BlockPos target,
			double reach, double eyeReach, ScaffoldPlan plan, Set<Pos> existingColumns, Set<Pos> occupiedColumns) {
		List<ColumnCandidate> candidates = collectCandidates(
			level, body, target, plan, existingColumns, occupiedColumns);
		int[] standOffsets = {-1, 0, -2, -3, 1};
		for (ColumnCandidate candidate : candidates) {
			for (int dy : standOffsets) {
				int standY = target.getY() + dy;
				if (standY <= level.getMinY() + 1) {
					continue;
				}
				boolean touchesTarget = candidate.targetDist == 0 && dy <= 0 && dy >= -1;
				if (touchesTarget || candidate.targetDist > reach * reach || !StandFinder.reaches(
						candidate.x + 0.5, standY, candidate.z + 0.5, target, eyeReach)) {
					continue;
				}
				int topBlockY = standY - 1;
				Optional<PlacementTarget> next = checkColumn(level, body, candidate.x, candidate.z, topBlockY, reach)
					.filter(column -> !plan.blocksWork(column.x(), column.z(), column.baseY()))
					.filter(column -> !plan.aboveBuilding(column.x(), column.z(), column.baseY()))
					.filter(column -> !isRoofed(level, column, target.getY() + ROOF_SCAN_ABOVE_TARGET));
				if (next.isPresent()) {
					return next;
				}
			}
		}
		return Optional.empty();
	}

	private static boolean isRoofed(ServerLevel level, PlacementTarget column, int maxY) {
		for (int y = column.topBlockY() + 3; y <= maxY; y++) {
			if (!isPassableTop(level, new BlockPos(column.x(), y, column.z()))) {
				return true;
			}
		}
		return false;
	}

	private static Optional<PlacementTarget> checkColumn(ServerLevel level, CitizenEntity body, int sx, int sz,
			int topBlockY, double reach) {
		return columnShape(level, sx, sz, topBlockY).filter(column -> {
			if (nextBlockInColumn(level, column).isPresent()) {
				return canReachSpot(body, column.basePos(), reach);
			}
			BlockPos topStand = new BlockPos(sx, topBlockY + 1, sz);
			return !level.getBlockState(topStand).is(Blocks.SCAFFOLDING) && canReachSpot(body, topStand, reach);
		});
	}

	static Optional<PlacementTarget> columnShape(ServerLevel level, int sx, int sz, int topBlockY) {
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
				break;
			}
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
			BlockPos target, double reach, double eyeReach, ScaffoldPlan plan) {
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
					double targetDistSqr = distanceSqr(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
						target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
					if (dx * dx + dz * dz > reach * reach || !StandFinder.reaches(pos.getX() + 0.5, pos.getY() + 1.0,
								pos.getZ() + 0.5, target, eyeReach) || state.is(Blocks.SCAFFOLDING) || !isReplaceable(state)
							|| level.getBlockState(pos.below()).is(Blocks.SCAFFOLDING)
							|| level.getBlockState(pos.above()).is(Blocks.SCAFFOLDING)
							|| plan.aboveBuilding(pos.getX(), pos.getZ(), pos.getY())
							|| plan.blocksWork(pos.getX(), pos.getZ(), pos.getY())
							|| isRoofed(level, new PlacementTarget(pos.getX(), pos.getZ(), y, y, true),
								target.getY() + ROOF_SCAN_ABOVE_TARGET)) {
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
					boolean interior = plan.isFutureWork(Positions.toPos(pos))
						|| plan.insideFootprint(pos.getX(), pos.getZ());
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

	public static Optional<BlockPos> nextEscapeBridgeBlock(ServerLevel level, BlockPos feet, Set<Pos> scaffolding) {
		int bridgeY = feet.getY() - 1;
		Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
		Map<BlockPos, Integer> depth = new HashMap<>();
		ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
		for (Pos p : scaffolding) {
			BlockPos start = Positions.toBlockPos(p);
			if (p.y() == bridgeY && isLoaded(level, start) && level.getBlockState(start).is(Blocks.SCAFFOLDING)) {
				depth.put(start, 0);
				frontier.add(start);
			}
		}
		while (!frontier.isEmpty()) {
			BlockPos cell = frontier.poll();
			if (stepsOntoBridge(feet, cell)) {
				return firstUnbuilt(level, cell, cameFrom);
			}
			int next = depth.get(cell) + 1;
			if (next >= ScaffoldingBlock.STABILITY_MAX_DISTANCE) {
				continue;
			}
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos neighbor = cell.relative(dir);
				if (!depth.containsKey(neighbor) && canCarryBridge(level, neighbor)) {
					depth.put(neighbor, next);
					cameFrom.put(neighbor, cell);
					frontier.add(neighbor);
				}
			}
		}
		return Optional.empty();
	}

	public static Optional<EscapeStep> nextEscapeStep(ServerLevel level, CitizenEntity body, Set<Pos> scaffolding,
			double reach) {
		BlockPos feet = body.blockPosition();
		Set<BlockPos> region = walkableRegion(level, feet);
		Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
		Map<BlockPos, Integer> spread = new HashMap<>();
		ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
		for (Pos p : scaffolding) {
			BlockPos start = Positions.toBlockPos(p);
			if (!withinEscapeRadius(feet, start) || !isLoaded(level, start)) {
				continue;
			}
			BlockState state = level.getBlockState(start);
			if (state.is(Blocks.SCAFFOLDING)) {
				spread.put(start, state.getValue(ScaffoldingBlock.DISTANCE));
				frontier.add(start);
			}
		}
		int visited = 0;
		while (!frontier.isEmpty() && visited++ < MAX_ESCAPE_NODES) {
			BlockPos cell = frontier.poll();
			if (!level.getBlockState(cell).is(Blocks.SCAFFOLDING) && joinsRegion(level, cell, region)) {
				return firstUnbuilt(level, cell, cameFrom).flatMap(place -> standFor(body, region, place, reach)
					.map(stand -> new EscapeStep(place, stand)));
			}
			int cellSpread = spread.get(cell);
			BlockPos up = cell.above();
			if (up.getY() <= feet.getY() && !spread.containsKey(up) && canHoldScaffolding(level, up)) {
				spread.put(up, cellSpread);
				cameFrom.put(up, cell);
				frontier.add(up);
			}
			if (cellSpread + 1 >= ScaffoldingBlock.STABILITY_MAX_DISTANCE) {
				continue;
			}
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				BlockPos side = cell.relative(dir);
				if (!spread.containsKey(side) && withinEscapeRadius(feet, side) && canHoldScaffolding(level, side)) {
					spread.put(side, cellSpread + 1);
					cameFrom.put(side, cell);
					frontier.add(side);
				}
			}
		}
		return Optional.empty();
	}

	private static boolean withinEscapeRadius(BlockPos feet, BlockPos pos) {
		return Math.abs(pos.getX() - feet.getX()) <= ESCAPE_RADIUS && Math.abs(pos.getZ() - feet.getZ()) <= ESCAPE_RADIUS;
	}

	static boolean canHoldScaffolding(ServerLevel level, BlockPos pos) {
		if (!isLoaded(level, pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		return state.is(Blocks.SCAFFOLDING) || isReplaceable(state);
	}

	private static boolean joinsRegion(ServerLevel level, BlockPos cell, Set<BlockPos> region) {
		BlockPos top = cell.above();
		if (!isPassableTop(level, top) || !isPassableTop(level, top.above())) {
			return false;
		}
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			if (region.contains(top.relative(dir))) {
				return true;
			}
		}
		return false;
	}

	private static Optional<BlockPos> standFor(CitizenEntity body, Set<BlockPos> region, BlockPos place, double reach) {
		return region.stream()
			.filter(stand -> distanceSqr(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
				place.getX() + 0.5, place.getY(), place.getZ() + 0.5) <= reach * reach)
			.min(Comparator.comparingDouble(stand -> body.distanceToSqr(stand.getX() + 0.5, stand.getY(),
				stand.getZ() + 0.5)));
	}

	private static Set<BlockPos> walkableRegion(ServerLevel level, BlockPos start) {
		Set<BlockPos> region = new HashSet<>();
		ArrayDeque<BlockPos> frontier = new ArrayDeque<>();
		region.add(start);
		frontier.add(start);
		while (!frontier.isEmpty() && region.size() < MAX_REGION_STANDS) {
			BlockPos stand = frontier.poll();
			for (Direction dir : Direction.Plane.HORIZONTAL) {
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos next = stand.relative(dir).above(dy);
					if (!region.contains(next) && withinEscapeRadius(start, next) && isStand(level, next)) {
						region.add(next);
						frontier.add(next);
					}
				}
			}
		}
		return region;
	}

	static boolean isStand(ServerLevel level, BlockPos pos) {
		if (!isLoaded(level, pos)) {
			return false;
		}
		BlockPos below = pos.below();
		BlockState belowState = level.getBlockState(below);
		return (belowState.is(Blocks.SCAFFOLDING) || isSturdyBase(level, below, belowState)
				|| isSlope(level, below, belowState))
			&& isPassableTop(level, pos) && isPassableTop(level, pos.above());
	}

	private static boolean isSlope(ServerLevel level, BlockPos pos, BlockState state) {
		return (state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock)
			&& !state.getCollisionShape(level, pos).isEmpty();
	}

	private static boolean stepsOntoBridge(BlockPos feet, BlockPos cell) {
		BlockPos top = cell.above();
		return top.getY() == feet.getY() && Math.abs(top.getX() - feet.getX()) + Math.abs(top.getZ() - feet.getZ()) == 1;
	}

	private static boolean canCarryBridge(ServerLevel level, BlockPos pos) {
		if (!isLoaded(level, pos)) {
			return false;
		}
		BlockState state = level.getBlockState(pos);
		return (state.is(Blocks.SCAFFOLDING) || isReplaceable(state))
			&& isPassableTop(level, pos.above()) && isPassableTop(level, pos.above(2));
	}

	private static Optional<BlockPos> firstUnbuilt(ServerLevel level, BlockPos end, Map<BlockPos, BlockPos> cameFrom) {
		List<BlockPos> route = new ArrayList<>();
		for (BlockPos cell = end; cell != null; cell = cameFrom.get(cell)) {
			route.add(cell);
		}
		for (int i = route.size() - 1; i >= 0; i--) {
			if (!level.getBlockState(route.get(i)).is(Blocks.SCAFFOLDING)) {
				return Optional.of(route.get(i));
			}
		}
		return Optional.empty();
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
		if (!isLoaded(level, blockPos)) {
			return 0;
		}
		BlockState state = level.getBlockState(blockPos);
		if (!state.is(Blocks.SCAFFOLDING)) {
			return 0;
		}
		return state.getValue(ScaffoldingBlock.DISTANCE);
	}

	private static boolean isLoaded(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
	}

	public static boolean isUpOnScaffolding(ServerLevel level, CitizenEntity body) {
		BlockPos feet = body.blockPosition();
		if (level.getBlockState(feet.below()).is(Blocks.SCAFFOLDING)) {
			return true;
		}
		return level.getBlockState(feet).is(Blocks.SCAFFOLDING) && !body.onGround();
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
			ScaffoldPlan plan, Set<Pos> existingColumns, Set<Pos> occupiedColumns) {
		List<ColumnCandidate> candidates = new ArrayList<>();
		for (int dx = -MAX_COLUMN_RING; dx <= MAX_COLUMN_RING; dx++) {
			for (int dz = -MAX_COLUMN_RING; dz <= MAX_COLUMN_RING; dz++) {
				int x = target.getX() + dx;
				int z = target.getZ() + dz;
				Pos column = new Pos(x, 0, z);
				boolean existing = existingColumns.contains(column);
				if (occupiedColumns.contains(column) || (!existing && touchesColumn(existingColumns, x, z))) {
					continue;
				}
				boolean interior = plan.insideFootprint(x, z) || hasCarpetInColumn(level, x, z, target.getY());
				int coverage = plan.coverage(x, z, target.getY());
				double targetDist = dx * dx + dz * dz;
				double bodyDist = body.distanceToSqr(x + 0.5, body.getY(), z + 0.5);
				candidates.add(new ColumnCandidate(x, z, existing, interior, coverage, targetDist, bodyDist));
			}
		}
		candidates.sort(Comparator.comparing((ColumnCandidate c) -> !c.existing)
			.thenComparing(c -> c.interior)
			.thenComparingInt(c -> -c.coverage)
			.thenComparingDouble(c -> c.targetDist)
			.thenComparingDouble(c -> c.bodyDist));
		return candidates;
	}

	private static boolean touchesColumn(Set<Pos> columns, int x, int z) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if ((dx != 0 || dz != 0) && columns.contains(new Pos(x + dx, 0, z + dz))) {
					return true;
				}
			}
		}
		return false;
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

	private record ColumnCandidate(int x, int z, boolean existing, boolean interior, int coverage, double targetDist,
			double bodyDist) {
	}
}
