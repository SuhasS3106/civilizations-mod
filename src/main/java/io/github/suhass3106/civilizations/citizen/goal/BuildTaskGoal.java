package io.github.suhass3106.civilizations.citizen.goal;

import com.mojang.logging.LogUtils;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.FarWalk;
import io.github.suhass3106.civilizations.construction.ScaffoldingSupport;
import io.github.suhass3106.civilizations.construction.StandFinder;
import io.github.suhass3106.civilizations.construction.TrapGuard;
import io.github.suhass3106.civilizations.rail.RailBuilderDispatch;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class BuildTaskGoal extends Goal {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final double SPEED = 0.6;
	private static final int RECHECK_TICKS = 10;
	private static final double CENTRE_PULL = 0.2;
	private static final double MAX_CENTRE_STEP = 0.08;
	private static final double MOVED = 0.5;
	private static final int STALL_TICKS = 50;
	private static final int MAX_STALLS = 3;
	private static final int MAX_ATTEMPT_TICKS = 1200;
	private static final int TOWER_WAIT_TICKS = 40;
	private static final int MAX_TOWER_WAITS = 3;
	private static final int FAILURES_BEFORE_LONG_ARM = 6;
	private static final int FAILURES_BEFORE_LEAVING = 2;
	private final CitizenEntity body;
	private WorkItem current;
	private ScaffoldingSupport.PlacementTarget activeColumn;
	private ScaffoldingSupport.PlacementTarget climbColumn;
	private Vec3 anchor = Vec3.ZERO;
	private int stillTicks;
	private int stalls;
	private int attemptTicks;
	private int swings;
	private int sinceSwing;
	private int recheckCooldown;
	private int failuresInARow;
	private Pos waitedFor;
	private int towerWaits;
	private boolean longArm;
	private boolean regrouped;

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
		return true;
	}

	@Override
	public void start() {
		reset();
	}

	@Override
	public void stop() {
		activeColumn = null;
		climbColumn = null;
		current = null;
	}

	private void reset() {
		current = body.task().orElse(null);
		stalls = 0;
		attemptTicks = 0;
		swings = 0;
		sinceSwing = 0;
		recheckCooldown = 0;
		activeColumn = null;
		climbColumn = null;
		longArm = false;
		regrouped = false;
		progressed();
		body.getNavigation().stop();
	}

	private void progressed() {
		anchor = body.position();
		stillTicks = 0;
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
		BlockPos target = Positions.toBlockPos(item.pos());
		boolean steady = body.onGround() || body.isInWater();
		if (steady && !StandFinder.touches(body, target)
				&& (longArm || StandFinder.reaches(body, target, civ.builderEyeReach()))) {
			activeColumn = null;
			climbColumn = null;
			swingAtTarget(civ, target);
			return;
		}
		if (attemptTicks++ > MAX_ATTEMPT_TICKS || stalledTooOften()) {
			giveUp(level, civ);
			return;
		}
		if (climbColumn != null) {
			if (climbInside(climbColumn)) {
				return;
			}
			climbColumn = null;
		}
		Optional<Village> village = body.village();
		if (activeColumn != null && village.isPresent() && continueColumn(level, civ, village.get())) {
			return;
		}
		boolean canPlan = steady || body.onClimbable();
		if (!canPlan || !body.getNavigation().isDone()) {
			return;
		}
		if (recheckCooldown > 0) {
			recheckCooldown--;
			return;
		}
		recheckCooldown = RECHECK_TICKS;
		village.ifPresent(v -> plan(level, civ, v, target));
	}

	private boolean stalledTooOften() {
		boolean jumping = !body.onGround() && !body.isInWater() && !body.onClimbable();
		if (!jumping && body.position().distanceTo(anchor) > MOVED) {
			progressed();
			return false;
		}
		if (++stillTicks < STALL_TICKS) {
			return false;
		}
		progressed();
		activeColumn = null;
		climbColumn = null;
		recheckCooldown = 0;
		body.getNavigation().stop();
		return ++stalls >= MAX_STALLS;
	}

	private void plan(ServerLevel level, CivServer civ, Village village, BlockPos target) {
		Set<Pos> occupied = ScaffoldingSupport.occupiedColumns(level, village, body);
		Optional<Path> route = StandFinder.pathInReach(level, body, target, civ.builderEyeReach(), occupied)
			.or(() -> FarWalk.leg(body, target).flatMap(leg -> StandFinder.pathTo(body, leg)))
			.or(() -> StandFinder.legTowards(body, target));
		if (route.isPresent() && body.getNavigation().moveTo(route.get(), SPEED)) {
			return;
		}
		double reach = civ.builderReach();
		Optional<ScaffoldingSupport.PlacementTarget> escape = escapeBridge(level, village);
		if (escape.isEmpty() && waitForSharedTower(level, civ, occupied, target, reach)) {
			return;
		}
		Optional<ScaffoldingSupport.PlacementTarget> next = escape
			.or(() -> ScaffoldingSupport.nextPlacement(level, body, village, target, reach, civ.builderEyeReach(),
				othersPlannedColumns(civ, village), occupied));
		if (next.isPresent()) {
			useColumn(level, civ, village, next.get());
			return;
		}
		if (!regrouped) {
			regrouped = true;
			if (goBackToTheGround(level, village)) {
				return;
			}
		}
		if (claims(civ).flatMap(c -> c.claimOf(body.citizenId()).map(c::failures)).orElse(0)
				>= FAILURES_BEFORE_LONG_ARM) {
			workFromTheNearestPlace(target);
			return;
		}
		giveUp(level, civ);
	}

	private boolean goBackToTheGround(ServerLevel level, Village village) {
		Optional<BlockPos> ground = ScaffoldingSupport.isUpOnScaffolding(level, body)
			? ScaffoldingSupport.nearestGroundSpot(level, body, village.scaffolding)
			: TrapGuard.outsideSpot(level, village, body);
		return ground.flatMap(spot -> StandFinder.pathTo(body, spot))
			.filter(path -> body.getNavigation().moveTo(path, SPEED))
			.isPresent();
	}

	private void useColumn(ServerLevel level, CivServer civ, Village village,
			ScaffoldingSupport.PlacementTarget column) {
		sinceSwing = 0;
		if (ScaffoldingSupport.nextBlockInColumn(level, column).isPresent()) {
			activeColumn = column;
			continueColumn(level, civ, village);
			return;
		}
		if (climbInside(column)) {
			climbColumn = column;
			return;
		}
		body.getNavigation().moveTo(column.x() + 0.5, column.topBlockY() + 1, column.z() + 0.5, SPEED);
	}

	private void workFromTheNearestPlace(BlockPos target) {
		Optional<Path> path = StandFinder.pathTowards(body, target)
			.filter(p -> p.getEndNode() != null && p.getNodeCount() > 1);
		if (path.isPresent() && !path.get().getEndNode().asBlockPos().equals(body.blockPosition())
				&& body.getNavigation().moveTo(path.get(), SPEED)) {
			return;
		}
		longArm = true;
		LOGGER.warn("No builder can reach the work at {}. A builder does it from {}.",
			target.toShortString(), body.blockPosition().toShortString());
	}

	private boolean continueColumn(ServerLevel level, CivServer civ, Village village) {
		Optional<BlockPos> next = ScaffoldingSupport.nextBlockInColumn(level, activeColumn);
		if (next.isEmpty() || !ScaffoldingSupport.canPlaceInColumn(level, next.get())) {
			dropColumn();
			return false;
		}
		tickPlacement(level, civ, village, next.get(), civ.builderReach());
		return true;
	}

	private void dropColumn() {
		activeColumn = null;
		sinceSwing = 0;
	}

	private Optional<SiteClaims> claims(CivServer civ) {
		return Optional.ofNullable(civ.siteClaims().get(body.villageId()))
			.filter(c -> c.claimOf(body.citizenId()).isPresent());
	}

	private void giveUp(ServerLevel level, CivServer civ) {
		body.getNavigation().stop();
		activeColumn = null;
		climbColumn = null;
		Optional<SiteClaims> claims = claims(civ);
		if (claims.isEmpty()) {
			stalls = 0;
			attemptTicks = 0;
			return;
		}
		claims.get().giveUp(body.citizenId(), level.getGameTime());
		body.clearTask();
		if (++failuresInARow >= FAILURES_BEFORE_LEAVING) {
			failuresInARow = 0;
			body.village().ifPresent(village -> TrapGuard.freeIfEnclosed(level, civ, village, body));
		}
	}

	private boolean waitForSharedTower(ServerLevel level, CivServer civ, Set<Pos> occupied, BlockPos target,
			double reach) {
		boolean sharedTowerInReach = occupied.stream().anyMatch(column -> {
			double dx = column.x() - target.getX();
			double dz = column.z() - target.getZ();
			return dx * dx + dz * dz <= reach * reach;
		});
		Optional<SiteClaims> claims = claims(civ);
		if (!sharedTowerInReach || claims.isEmpty()) {
			return false;
		}
		Pos pos = Positions.toPos(target);
		if (!pos.equals(waitedFor)) {
			waitedFor = pos;
			towerWaits = 0;
		}
		if (towerWaits++ >= MAX_TOWER_WAITS) {
			return false;
		}
		claims.get().postpone(body.citizenId(), level.getGameTime() + TOWER_WAIT_TICKS);
		body.clearTask();
		return true;
	}

	public List<BlockPos> intendedScaffolding(ServerLevel level) {
		ScaffoldingSupport.PlacementTarget column = activeColumn;
		if (column == null) {
			return List.of();
		}
		if (column.horizontal()) {
			return ScaffoldingSupport.nextBlockInColumn(level, column).stream().toList();
		}
		List<BlockPos> missing = new ArrayList<>();
		for (int y = column.baseY(); y <= column.topBlockY(); y++) {
			BlockPos pos = new BlockPos(column.x(), y, column.z());
			if (!level.getBlockState(pos).is(Blocks.SCAFFOLDING)) {
				missing.add(pos);
			}
		}
		return missing;
	}

	public Optional<Pos> plannedColumn() {
		ScaffoldingSupport.PlacementTarget column = activeColumn;
		if (column == null || column.horizontal()) {
			return Optional.empty();
		}
		return Optional.of(new Pos(column.x(), 0, column.z()));
	}

	private Set<Pos> othersPlannedColumns(CivServer civ, Village village) {
		Set<Pos> planned = new HashSet<>();
		for (Citizen citizen : village.citizens) {
			civ.bodies().body(village.id, citizen.id)
				.filter(other -> other != body)
				.flatMap(CitizenEntity::plannedScaffoldColumn)
				.ifPresent(planned::add);
		}
		return planned;
	}

	private boolean climbInside(ScaffoldingSupport.PlacementTarget column) {
		boolean inColumn = body.getBlockX() == column.x() && body.getBlockZ() == column.z();
		if (!inColumn || body.getY() >= column.topBlockY() + 1) {
			return false;
		}
		body.getNavigation().stop();
		double dx = Mth.clamp((column.x() + 0.5 - body.getX()) * CENTRE_PULL, -MAX_CENTRE_STEP, MAX_CENTRE_STEP);
		double dz = Mth.clamp((column.z() + 0.5 - body.getZ()) * CENTRE_PULL, -MAX_CENTRE_STEP, MAX_CENTRE_STEP);
		body.setDeltaMovement(dx, body.getDeltaMovement().y, dz);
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
					dropColumn();
				}
			}
			return;
		}
		body.getNavigation().stop();
		if (body.onClimbable() && !body.onGround() && body.getY() < py) {
			body.getJumpControl().jump();
		}
		body.getLookControl().setLookAt(px, py + 0.5, pz);
		sinceSwing++;
		if (sinceSwing == 1) {
			body.swing(InteractionHand.MAIN_HAND);
		}
		if (sinceSwing < Math.max(1, civ.swingTicks() / 2)) {
			return;
		}
		sinceSwing = 0;
		if (!ScaffoldingSupport.placeScaffolding(level, village, nextPos)) {
			dropColumn();
			return;
		}
		civ.markDirty();
		progressed();
		if (activeColumn.horizontal() || nextPos.getY() >= activeColumn.topBlockY()) {
			activeColumn = null;
			recheckCooldown = 0;
		}
	}

	private void swingAtTarget(CivServer civ, BlockPos target) {
		body.getNavigation().stop();
		body.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
		progressed();
		sinceSwing++;
		if (swings == 0 || sinceSwing >= civ.swingTicks()) {
			body.swing(InteractionHand.MAIN_HAND);
			swings++;
			sinceSwing = 0;
		}
		if (swings >= 2) {
			failuresInARow = 0;
			claims(civ).ifPresent(c -> c.reached(body.citizenId()));
			RailBuilderDispatch.reached(civ, body);
		}
	}
}
