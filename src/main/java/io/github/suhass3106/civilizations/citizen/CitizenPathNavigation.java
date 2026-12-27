package io.github.suhass3106.civilizations.citizen;

import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

public final class CitizenPathNavigation extends GroundPathNavigation {
	private static final int CLIMB_STUCK_GRACE_TICKS = 40;
	private static final int SIDE_OF_A_PATH = 1;
	private static final int HEAD_ROOM = 2;
	private double lastClimbY;
	private long lastClimbTime;

	public CitizenPathNavigation(Mob mob, Level level) {
		super(mob, level);
		this.lastClimbY = mob.getY();
	}

	@Override
	protected PathFinder createPathFinder(int maxVisitedNodes) {
		this.nodeEvaluator = new CitizenNodeEvaluator();
		return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
	}

	@Override
	protected boolean canUpdatePath() {
		return super.canUpdatePath() || mob.onClimbable() || isTouchingScaffolding();
	}

	@Override
	public boolean shouldRecomputePath(BlockPos changed) {
		return super.shouldRecomputePath(changed) && isNearTheWayAhead(changed);
	}

	private boolean isNearTheWayAhead(BlockPos changed) {
		return IntStream.range(path.getNextNodeIndex(), path.getNodeCount()).mapToObj(path::getNode)
			.anyMatch(node -> Math.abs(node.x - changed.getX()) <= SIDE_OF_A_PATH
				&& Math.abs(node.z - changed.getZ()) <= SIDE_OF_A_PATH
				&& changed.getY() >= node.y - 1 && changed.getY() <= node.y + HEAD_ROOM);
	}

	public boolean canSearchNow() {
		return canUpdatePath();
	}

	@Override
	public boolean canCutCorner(PathType type) {
		if (path != null && !path.isDone()) {
			Node current = path.getNextNode();
			Node next = path.getNextNodeIndex() + 1 < path.getNodeCount()
				? path.getNode(path.getNextNodeIndex() + 1)
				: null;
			if (current.y != mob.getBlockY() || isScaffolding(current.asBlockPos())
					|| (next != null && (next.y != current.y || isScaffolding(next.asBlockPos())))) {
				return false;
			}
		}
		return super.canCutCorner(type);
	}

	@Override
	protected void followThePath() {
		if (path != null && !path.isDone()) {
			Node target = path.getNextNode();
			BlockPos targetPos = target.asBlockPos();
			boolean climbing = mob.onClimbable()
				|| isTouchingScaffolding()
				|| isScaffolding(targetPos)
				|| isScaffolding(targetPos.below());
			if (climbing) {
				Vec3 tempPos = getTempMobPos();
				double dx = Math.abs(mob.getX() - (target.x + 0.5));
				double dz = Math.abs(mob.getZ() - (target.z + 0.5));
				double dy = target.y - mob.getY();
				boolean topOfTower = !isScaffolding(targetPos) && isScaffolding(targetPos.below());
				boolean reachedY;
				if (dy > 0) {
					reachedY = topOfTower ? mob.getY() >= target.y - 0.01 : dy < 0.15;
				} else if (dy < 0) {
					reachedY = Math.abs(dy) < 0.35;
				} else {
					reachedY = Math.abs(dy) < 0.5;
				}
				if (dx < 0.45 && dz < 0.45 && reachedY) {
					path.advance();
				}
				doStuckDetection(tempPos);
				return;
			}
		}
		super.followThePath();
	}

	@Override
	protected void doStuckDetection(Vec3 pos) {
		if (mob.onClimbable() || isTouchingScaffolding()) {
			long now = level.getGameTime();
			if (Math.abs(mob.getY() - lastClimbY) > 0.05) {
				lastClimbY = mob.getY();
				lastClimbTime = now;
			}
			if (now - lastClimbTime < CLIMB_STUCK_GRACE_TICKS) {
				lastStuckCheck = tick;
				lastStuckCheckPos = pos;
				timeoutTimer = 0;
				lastTimeoutCheck = now;
				return;
			}
		} else {
			lastClimbY = mob.getY();
		}
		super.doStuckDetection(pos);
	}

	@Override
	public void tick() {
		super.tick();
		boolean sneak = false;
		if (!isDone() && path != null && !path.isDone()) {
			Node next = path.getNextNode();
			BlockPos nextPos = next.asBlockPos();
			boolean climbable = mob.onClimbable() || isScaffolding(mob.blockPosition());
			boolean nextOrBelowScaffolding = isScaffolding(nextPos) || isScaffolding(nextPos.below());
			boolean sameColumn = next.x == mob.getBlockX() && next.z == mob.getBlockZ();
			if (mob.getY() < next.y && (climbable || nextOrBelowScaffolding)) {
				if (sameColumn && mob.onClimbable()) {
					centerInColumn(next.x, next.z);
					mob.getJumpControl().jump();
				} else {
					mob.getMoveControl().setWantedPosition(next.x + 0.5, mob.getY(), next.z + 0.5, speedModifier);
					if (mob.onClimbable()) {
						mob.getJumpControl().jump();
					}
				}
			} else if (next.y < mob.getY() - 0.1 && (isScaffolding(mob.blockPosition().below()) || mob.onClimbable())) {
				if (sameColumn) {
					centerInColumn(next.x, next.z);
				} else {
					mob.getMoveControl().setWantedPosition(next.x + 0.5, mob.getY(), next.z + 0.5, speedModifier);
				}
				sneak = true;
			}
		}
		mob.setShiftKeyDown(sneak);
	}

	private void centerInColumn(int x, int z) {
		double dx = Mth.clamp((x + 0.5 - mob.getX()) * 0.2, -0.08, 0.08);
		double dz = Mth.clamp((z + 0.5 - mob.getZ()) * 0.2, -0.08, 0.08);
		mob.setDeltaMovement(dx, mob.getDeltaMovement().y, dz);
		mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0.0);
	}

	@Override
	public void stop() {
		mob.setShiftKeyDown(false);
		super.stop();
	}

	private boolean isTouchingScaffolding() {
		BlockPos feet = mob.blockPosition();
		return isScaffolding(feet) || isScaffolding(feet.below());
	}

	private boolean isScaffolding(BlockPos pos) {
		return level.getBlockState(pos).is(Blocks.SCAFFOLDING);
	}
}
