package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.DoorwayTraffic;
import io.github.suhass3106.civilizations.construction.ScaffoldingSupport;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

public final class YieldAtDoorwayGoal extends Goal {
	private static final double SPEED = 0.6;
	private static final int MAX_YIELD_TICKS = 100;
	private static final int COOLDOWN_TICKS = 60;
	private static final int WAIT_RADIUS = 3;
	private static final double MIN_WAIT_DISTANCE_SQR = 2.0 * 2.0;
	private static final int MAX_PATH_CHECKS = 5;
	private final CitizenEntity body;
	private long startedAt;
	private long cooldownUntil;

	public YieldAtDoorwayGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (body.level().getGameTime() < cooldownUntil) {
			DoorwayTraffic.forgetYield(body);
			return false;
		}
		return DoorwayTraffic.mustYield(body).isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return body.level().getGameTime() - startedAt < MAX_YIELD_TICKS && DoorwayTraffic.mustYield(body).isPresent();
	}

	@Override
	public void start() {
		startedAt = body.level().getGameTime();
		body.getNavigation().stop();
		DoorwayTraffic.mustYield(body)
			.flatMap(this::waitSpot)
			.ifPresent(spot -> body.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, SPEED));
	}

	@Override
	public void tick() {
		DoorwayTraffic.mustYield(body).ifPresent(y -> body.getLookControl().setLookAt(y.holder()));
	}

	@Override
	public void stop() {
		if (body.level().getGameTime() - startedAt >= MAX_YIELD_TICKS) {
			cooldownUntil = body.level().getGameTime() + COOLDOWN_TICKS;
		}
		DoorwayTraffic.forgetYield(body);
		body.getNavigation().stop();
	}

	private Optional<BlockPos> waitSpot(DoorwayTraffic.Yield yield) {
		Level level = body.level();
		BlockPos key = yield.key();
		Set<BlockPos> holderPath = remainingPath(yield.holder());
		int sideX = body.getBlockX() - key.getX();
		int sideZ = body.getBlockZ() - key.getZ();
		if (sideX == 0 && sideZ == 0) {
			sideX = key.getX() - yield.holder().getBlockX();
			sideZ = key.getZ() - yield.holder().getBlockZ();
		}
		List<BlockPos> spots = new ArrayList<>();
		for (int dx = -WAIT_RADIUS; dx <= WAIT_RADIUS; dx++) {
			for (int dz = -WAIT_RADIUS; dz <= WAIT_RADIUS; dz++) {
				if (dx * sideX + dz * sideZ <= 0) {
					continue;
				}
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos spot = key.offset(dx, dy, dz);
					if (standable(level, spot) && farFromRun(spot, yield.run()) && !holderPath.contains(spot)) {
						spots.add(spot);
					}
				}
			}
		}
		spots.sort(Comparator.comparingDouble(spot -> score(spot, holderPath)));
		return spots.stream()
			.limit(MAX_PATH_CHECKS)
			.filter(this::reachable)
			.findFirst();
	}

	private double score(BlockPos spot, Set<BlockPos> holderPath) {
		double distance = body.distanceToSqr(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			if (holderPath.contains(spot.relative(dir))) {
				return distance + 16.0;
			}
		}
		return distance;
	}

	private boolean reachable(BlockPos spot) {
		Path path = body.getNavigation().createPath(spot, 0);
		return ScaffoldingSupport.reachesTarget(path, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
	}

	private static Set<BlockPos> remainingPath(CitizenEntity holder) {
		Set<BlockPos> nodes = new HashSet<>();
		nodes.add(holder.blockPosition());
		Path path = holder.getNavigation().getPath();
		if (path != null) {
			for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
				nodes.add(path.getNode(i).asBlockPos());
			}
		}
		return nodes;
	}

	private static boolean farFromRun(BlockPos spot, Set<BlockPos> run) {
		for (BlockPos pos : run) {
			double dx = spot.getX() - pos.getX();
			double dz = spot.getZ() - pos.getZ();
			if (dx * dx + dz * dz < MIN_WAIT_DISTANCE_SQR) {
				return false;
			}
		}
		return true;
	}

	private static boolean standable(Level level, BlockPos spot) {
		BlockPos below = spot.below();
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
			&& level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()
			&& level.getBlockState(spot.above()).getCollisionShape(level, spot.above()).isEmpty();
	}
}
