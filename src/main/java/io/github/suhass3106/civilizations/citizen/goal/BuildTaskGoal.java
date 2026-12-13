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
	private BlockPos placingAt;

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
	public void start() {
		reset();
	}

	@Override
	public void stop() {
		placingAt = null;
	}

	private void reset() {
		current = body.task().orElse(null);
		swings = 0;
		sinceSwing = 0;
		recheckCooldown = 0;
		placingAt = null;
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
			placingAt = null;
			swingAtTarget(civ, x, y + 0.5, z);
			return;
		}
		if (placingAt != null) {
			if (tickPlacement(level, civ, reach)) {
				return;
			}
			placingAt = null;
			recheckCooldown = RECHECK_TICKS;
			return;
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
		Optional<Village> village = body.village();
		if (village.isPresent()) {
			Optional<BlockPos> next = ScaffoldingSupport.nextPlacement(level, body, village.get(), targetPos, reach);
			if (next.isPresent()) {
				placingAt = next.get();
				sinceSwing = 0;
				extendGrace(level, civ);
				tickPlacement(level, civ, reach);
				return;
			}
		}
		recheckCooldown = RECHECK_TICKS;
		body.getNavigation().moveTo(x, y, z, SPEED);
	}

	private boolean tickPlacement(ServerLevel level, CivServer civ, double reach) {
		Optional<Village> village = body.village();
		if (village.isEmpty() || placingAt == null) {
			return false;
		}
		double px = placingAt.getX() + 0.5;
		double py = placingAt.getY();
		double pz = placingAt.getZ() + 0.5;
		double placeReach = body.onGround() ? reach : Math.min(reach, 1.5);
		if (body.distanceToSqr(px, py, pz) > placeReach * placeReach) {
			if (body.getNavigation().isDone()) {
				BlockPos approach = ScaffoldingSupport.approachForPlacement(level, placingAt);
				if (!body.getNavigation().moveTo(approach.getX() + 0.5, approach.getY(), approach.getZ() + 0.5, SPEED)) {
					return false;
				}
			}
			extendGrace(level, civ);
			return true;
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
			boolean placed = ScaffoldingSupport.placeScaffolding(level, village.get(), placingAt);
			if (placed) {
				civ.markDirty();
			}
			sinceSwing = 0;
			placingAt = null;
			return placed;
		}
		return true;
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
