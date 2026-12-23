package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.construction.ScaffoldingSupport.PlacementTarget;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

final class RoofAccess {
	static final int RANGE = 8;
	private static final int MAX_STANDS = 400;

	private RoofAccess() {
	}

	static Optional<PlacementTarget> tower(ServerLevel level, CitizenEntity body, BlockPos target, double eyeReach,
			ScaffoldPlan plan, Set<Pos> occupiedColumns) {
		Set<BlockPos> seen = new HashSet<>(StandFinder.standsInReach(level, target, eyeReach));
		ArrayDeque<BlockPos> frontier = new ArrayDeque<>(seen);
		Map<BlockPos, PlacementTarget> towers = new HashMap<>();
		int visited = 0;
		while (!frontier.isEmpty() && visited++ < MAX_STANDS) {
			BlockPos stand = frontier.poll();
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				for (int rise = 1; rise >= -1; rise--) {
					BlockPos next = stand.relative(direction).above(rise);
					if (!inRange(target, next)) {
						continue;
					}
					if (ScaffoldingSupport.isStand(level, next)) {
						if (seen.add(next)) {
							frontier.add(next);
						}
					} else if (rise <= 0 && !occupiedColumns.contains(new Pos(next.getX(), 0, next.getZ()))) {
						unfinishedTower(level, plan, next).ifPresent(tower -> towers.putIfAbsent(tower.basePos(), tower));
					}
				}
			}
		}
		return StandFinder.nearestReachable(body, towers.keySet()).map(towers::get);
	}

	private static Optional<PlacementTarget> unfinishedTower(ServerLevel level, ScaffoldPlan plan, BlockPos top) {
		return ScaffoldingSupport.columnShape(level, top.getX(), top.getZ(), top.getY() - 1)
			.filter(column -> ScaffoldingSupport.nextBlockInColumn(level, column).isPresent())
			.filter(column -> !plan.blocksWork(column.x(), column.z(), column.baseY()))
			.filter(column -> !plan.aboveBuilding(column.x(), column.z(), column.baseY()));
	}

	private static boolean inRange(BlockPos target, BlockPos stand) {
		int dx = stand.getX() - target.getX();
		int dz = stand.getZ() - target.getZ();
		return dx * dx + dz * dz <= RANGE * RANGE;
	}
}
