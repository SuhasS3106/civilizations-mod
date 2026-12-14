package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.construction.ScaffoldingSupport;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

public final class BuildTaskGoal extends Goal {
	private static final double SPEED = 0.6;
	private static final int RECHECK_TICKS = 12;
	private final CitizenEntity body;
	private int swings;
	private int sinceSwing;
	private int recheckCooldown;
	private WorkItem current;
	private ScaffoldingSupport.PlacementTarget activeColumn;
	private ScaffoldingSupport.PlacementTarget climbColumn;

	public BuildTaskGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return body.task().isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return climbColumn != null;
	}

	@Override
	public void start() {
		reset();
	}

	@Override
	public void stop() {
		activeColumn = null;
		climbColumn = null;
	}

	private void reset() {
		current = body.task().orElse(null);
		swings = 0;
		sinceSwing = 0;
		recheckCooldown = 0;
		activeColumn = null;
		climbColumn = null;
	}

	@Override
	public void tick() {
		WorkItem item = body.task().orElse(null);
		if (item == null) {
			return;
		}
		if (item != current) {
			reset();
		}
		ServerLevel level = (ServerLevel) body.level();
		CivServer civ = CivServer.get(level.getServer());
		double x = item.pos().x() + 0.5;
		double y = item.pos().y();
		double z = item.pos().z() + 0.5;
		double reach = civ.builderReach();
		if (body.distanceToSqr(x, y, z) <= reach * reach) {
			activeColumn = null;
			swingAtTarget(civ, x, y + 0.5, z);
			return;
		}
		Optional<Village> village = body.village();
		boolean catchUp = village.isEmpty()
			|| village.get().backlog.size() > civ.executionSettings().nearCatchUpThreshold();
		if (climbColumn != null) {
			if (climbInside(climbColumn)) {
				extendGrace(level, civ);
				return;
			}
			climbColumn = null;
		}
		if (activeColumn != null) {
			if (catchUp) {
				activeColumn = null;
				sinceSwing = 0;
			} else {
				Optional<BlockPos> maybeNext = ScaffoldingSupport.nextBlockInColumn(level, activeColumn);
				if (maybeNext.isEmpty()) {
					activeColumn = null;
					sinceSwing = 0;
				} else if (!ScaffoldingSupport.canPlaceInColumn(level, maybeNext.get())) {
					activeColumn = null;
					sinceSwing = 0;
					recheckCooldown = RECHECK_TICKS;
					return;
				} else {
					tickPlacement(level, civ, village.get(), maybeNext.get(), reach);
					return;
				}
			}
		}
		if (!body.getNavigation().isDone()) {
			if (body.onClimbable()) {
				extendGrace(level, civ);
			}
			return;
		}
		if (recheckCooldown > 0) {
			recheckCooldown--;
			return;
		}
		BlockPos targetPos = Positions.toBlockPos(item.pos());
		Path path = body.getNavigation().createPath(targetPos, 1);
		if (ScaffoldingSupport.reachesTarget(path, x, y, z, reach)) {
			if (!body.getNavigation().moveTo(path, SPEED)) {
				recheckCooldown = RECHECK_TICKS;
				return;
			}
			if (body.onClimbable()) {
				extendGrace(level, civ);
			}
			return;
		}
		if (!catchUp) {
			Optional<ScaffoldingSupport.PlacementTarget> next = escapeBridge(level, village.get())
				.or(() -> ScaffoldingSupport.nextPlacement(level, body, village.get(), targetPos, reach));
			if (next.isPresent()) {
				activeColumn = next.get();
				sinceSwing = 0;
				Optional<BlockPos> first = ScaffoldingSupport.nextBlockInColumn(level, activeColumn);
				if (first.isPresent()) {
					extendGrace(level, civ);
					tickPlacement(level, civ, village.get(), first.get(), reach);
					return;
				}
				activeColumn = null;
				extendGrace(level, civ);
				ScaffoldingSupport.PlacementTarget finished = next.get();
				if (climbInside(finished)) {
					climbColumn = finished;
					return;
				}
				recheckCooldown = RECHECK_TICKS;
				body.getNavigation().moveTo(finished.x() + 0.5, finished.topBlockY() + 1, finished.z() + 0.5, SPEED);
				return;
			}
		}
		recheckCooldown = RECHECK_TICKS;
		body.getNavigation().moveTo(x, y, z, SPEED);
	}

	private boolean climbInside(ScaffoldingSupport.PlacementTarget column) {
		boolean inColumn = body.getBlockX() == column.x() && body.getBlockZ() == column.z();
		if (!inColumn || body.getY() >= column.topBlockY() + 1) {
			return false;
		}
		body.getNavigation().stop();
		body.getMoveControl().setWantedPosition(column.x() + 0.5, body.getY(), column.z() + 0.5, SPEED);
		body.getJumpControl().jump();
		return true;
	}

	private Optional<ScaffoldingSupport.PlacementTarget> escapeBridge(ServerLevel level, Village village) {
		if (village.scaffolding.isEmpty()
				|| ScaffoldingSupport.nearestGroundSpot(level, body, village.scaffolding).isPresent()) {
			return Optional.empty();
		}
		return ScaffoldingSupport.nextEscapeBridgeBlock(level, body.blockPosition(), village.scaffolding)
			.map(p -> new ScaffoldingSupport.PlacementTarget(p.getX(), p.getZ(), p.getY(), p.getY(), true));
	}

	private void tickPlacement(ServerLevel level, CivServer civ, Village village, BlockPos nextPos, double reach) {
		if (activeColumn == null) {
			return;
		}
		BlockPos standPos = activeColumn.horizontal() ? nextPos : activeColumn.basePos();
		double px = standPos.getX() + 0.5;
		double py = standPos.getY();
		double pz = standPos.getZ() + 0.5;
		double placeReach = body.onGround() ? reach : Math.min(reach, 1.5);
		if (activeColumn.horizontal()) {
			placeReach += ScaffoldingSupport.BRIDGE_REACH_MARGIN;
		}
		if (body.distanceToSqr(px, py, pz) > placeReach * placeReach) {
			if (body.getNavigation().isDone()) {
				BlockPos approach = activeColumn.horizontal()
					? ScaffoldingSupport.approachForPlacement(level, nextPos)
					: standPos;
				Path path = body.getNavigation().createPath(approach, 1);
				if (!ScaffoldingSupport.reachesTarget(path, approach.getX() + 0.5, approach.getY(),
						approach.getZ() + 0.5, reach) || !body.getNavigation().moveTo(path, SPEED)) {
					activeColumn = null;
					sinceSwing = 0;
					recheckCooldown = RECHECK_TICKS;
					return;
				}
			}
			extendGrace(level, civ);
			return;
		}
		body.getNavigation().stop();
		if (body.onClimbable() && !body.onGround() && body.getY() < py) {
			body.getJumpControl().jump();
		}
		body.getLookControl().setLookAt(px, py + 0.5, pz);
		extendGrace(level, civ);
		sinceSwing++;
		if (sinceSwing == 1) {
			body.swing(InteractionHand.MAIN_HAND);
		}
		if (sinceSwing >= Math.max(1, civ.swingTicks() / 2)) {
			boolean placed = ScaffoldingSupport.placeScaffolding(level, village, nextPos);
			sinceSwing = 0;
			if (!placed) {
				activeColumn = null;
				recheckCooldown = RECHECK_TICKS;
				return;
			}
			civ.markDirty();
			if (activeColumn.horizontal() || nextPos.getY() >= activeColumn.topBlockY()) {
				activeColumn = null;
			}
		}
	}

	private void swingAtTarget(CivServer civ, double x, double y, double z) {
		body.getNavigation().stop();
		body.getLookControl().setLookAt(x, y, z);
		sinceSwing++;
		if (swings == 0 || sinceSwing >= civ.swingTicks()) {
			body.swing(InteractionHand.MAIN_HAND);
			swings++;
			sinceSwing = 0;
		}
		if (swings >= 2) {
			NearWork work = civ.nearWork().get(body.villageId());
			if (work != null) {
				work.reached(body.citizenId());
			}
		}
	}

	private void extendGrace(ServerLevel level, CivServer civ) {
		Optional<Village> village = body.village();
		if (village.isEmpty() || village.get().backlog.size() > civ.executionSettings().nearCatchUpThreshold()) {
			return;
		}
		NearWork work = civ.nearWork().get(body.villageId());
		if (work != null) {
			int grace = civ.builderGraceTicks();
			work.extendGrace(body.citizenId(), level.getGameTime(), grace, grace * 2);
		}
	}
}
