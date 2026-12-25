package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.construction.ScaffoldPlan;
import io.github.suhass3106.civilizations.construction.ScaffoldingSupport;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class TeardownScaffoldingGoal extends Goal {
	private static final double SPEED = 0.6;
	private static final double ELEVATED_COLUMN_RADIUS_SQR = 5.0 * 5.0;
	private static final int MAX_WAIT_OTHER_TICKS = 200;
	private static final int MAX_SELF_DESCEND_TICKS = 120;
	private static final int DESCENT_SEARCH_RADIUS = 6;
	private static final int RECHECK_TICKS = 10;
	private static final int MAX_STILL_TICKS = 100;
	private static final int MAX_APPROACH_TICKS = 1200;
	private static final double MOVED = 0.5;
	private final CitizenEntity body;
	private final Set<Pos> outOfReach = new HashSet<>();
	private Set<Pos> structure = Set.of();
	private Vec3 anchor = Vec3.ZERO;
	private int stillTicks;
	private int approachTicks;
	private int sinceSwing;
	private int waitOtherTicks;
	private int selfDescendTicks;
	private Pos currentTarget;

	public TeardownScaffoldingGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (body.task().isPresent() || !(body.level() instanceof ServerLevel)) {
			return false;
		}
		Optional<Citizen> record = body.record();
		if (record.isEmpty()) {
			return false;
		}
		Citizen c = record.get();
		if (!c.livingAdult() || c.job != Job.BUILDER || c.striking) {
			return false;
		}
		Optional<Village> village = body.village();
		return village.filter(v -> !retired((ServerLevel) body.level(), v).isEmpty())
			.isPresent();
	}

	private static Set<Pos> retired(ServerLevel level, Village village) {
		if (village.scaffolding.isEmpty()) {
			return Set.of();
		}
		double reach = CivServer.get(level.getServer()).builderReach();
		return ScaffoldingSupport.retired(level, village, reach);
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
		reset();
	}

	private void reset() {
		sinceSwing = 0;
		waitOtherTicks = 0;
		selfDescendTicks = 0;
		currentTarget = null;
		structure = Set.of();
		outOfReach.clear();
		progressed();
	}

	private void progressed() {
		anchor = body.position();
		stillTicks = 0;
		approachTicks = 0;
	}

	private void setAside() {
		outOfReach.addAll(structure);
		structure = Set.of();
		progressed();
	}

	private Set<Pos> nextStructure(Set<Pos> retired) {
		List<Set<Pos>> structures = ScaffoldPlan.structures(retired);
		List<Set<Pos>> reachable = structures.stream()
			.filter(cells -> Collections.disjoint(cells, outOfReach))
			.toList();
		List<Set<Pos>> choices = reachable.isEmpty() ? structures : reachable;
		return choices.stream()
			.filter(cells -> !Collections.disjoint(cells, structure))
			.findFirst()
			.orElseGet(() -> choices.stream().min(Comparator.comparingDouble(this::distanceTo)).orElseThrow());
	}

	private double distanceTo(Set<Pos> cells) {
		return cells.stream()
			.mapToDouble(p -> body.distanceToSqr(p.x() + 0.5, body.getY(), p.z() + 0.5))
			.min()
			.orElse(Double.MAX_VALUE);
	}

	private boolean cannotApproach() {
		if (body.position().distanceTo(anchor) > MOVED) {
			anchor = body.position();
			stillTicks = 0;
		}
		return ++stillTicks > MAX_STILL_TICKS || ++approachTicks > MAX_APPROACH_TICKS;
	}

	@Override
	public void tick() {
		ServerLevel level = (ServerLevel) body.level();
		CivServer civ = CivServer.get(level.getServer());
		Optional<Village> maybeVillage = body.village();
		if (maybeVillage.isEmpty()) {
			return;
		}
		Village village = maybeVillage.get();
		Set<Pos> retired = retired(level, village);
		if (retired.isEmpty()) {
			return;
		}
		structure = nextStructure(retired);
		if (waitOrDescendElevatedBuilders(level, civ, village, retired)) {
			return;
		}
		Pos target = ScaffoldingSupport.sortedForTeardown(level, structure).getFirst();
		if (!target.equals(currentTarget)) {
			currentTarget = target;
			sinceSwing = 0;
		}
		BlockPos targetPos = Positions.toBlockPos(target);
		if (level.getChunkSource().getChunkNow(targetPos.getX() >> 4, targetPos.getZ() >> 4) == null) {
			setAside();
			return;
		}
		BlockState state = level.getBlockState(targetPos);
		if (!state.is(Blocks.SCAFFOLDING)) {
			village.scaffolding.remove(target);
			civ.markDirty();
			currentTarget = null;
			return;
		}
		double reach = civ.builderReach();
		boolean fromAfar = outOfReach.contains(target);
		if (!fromAfar && !inTeardownRange(level, targetPos, reach)) {
			if (cannotApproach()) {
				setAside();
			} else if (body.getNavigation().isDone() && stillTicks % RECHECK_TICKS == 1) {
				BlockPos approach = findTeardownApproach(level, village, targetPos, reach).orElse(targetPos);
				body.getNavigation().moveTo(approach.getX() + 0.5, approach.getY(), approach.getZ() + 0.5, SPEED);
			}
			return;
		}
		body.getNavigation().stop();
		body.getLookControl().setLookAt(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5);
		sinceSwing++;
		if (sinceSwing == 1) {
			body.swing(InteractionHand.MAIN_HAND);
		}
		if (sinceSwing >= Math.max(1, civ.swingTicks() / 2)) {
			if (ScaffoldingSupport.removeScaffolding(level, village, target, true)) {
				civ.markDirty();
			}
			sinceSwing = 0;
			currentTarget = null;
			progressed();
		}
	}

	private boolean waitOrDescendElevatedBuilders(ServerLevel level, CivServer civ, Village village,
			Set<Pos> retired) {
		double reach = civ.builderReach();
		if (isElevated(level, body, retired)
				|| ScaffoldingSupport.standsAboveBuildingNear(level, village, reach, body, retired)) {
			if (selfDescendTicks < MAX_SELF_DESCEND_TICKS) {
				selfDescendTicks++;
				if (body.getNavigation().isDone()) {
					Optional<BlockPos> ground = findDescentSpot(level, village);
					if (ground.isPresent()) {
						body.getNavigation().moveTo(ground.get().getX() + 0.5, ground.get().getY(), ground.get().getZ() + 0.5, SPEED);
					} else if (tickEscapeBridge(level, civ, village)) {
						selfDescendTicks = 0;
					}
				}
				return true;
			}
		} else {
			selfDescendTicks = 0;
		}
		boolean otherElevated = false;
		for (Citizen citizen : village.citizens) {
			if (!citizen.livingAdult() || citizen.job != Job.BUILDER || citizen.striking) {
				continue;
			}
			Optional<CitizenEntity> maybeBuilder = civ.bodies().body(village.id, citizen.id)
				.filter(b -> b.isAlive() && !b.isRemoved());
			if (maybeBuilder.isEmpty() || maybeBuilder.get() == body) {
				continue;
			}
			if (ScaffoldingSupport.standsAboveBuildingNear(level, village, reach, maybeBuilder.get(), structure)
					|| isElevated(level, maybeBuilder.get(), structure)) {
				otherElevated = true;
				break;
			}
		}
		if (!otherElevated) {
			waitOtherTicks = 0;
			return false;
		}
		waitOtherTicks++;
		return waitOtherTicks < MAX_WAIT_OTHER_TICKS;
	}

	private boolean tickEscapeBridge(ServerLevel level, CivServer civ, Village village) {
		double reach = civ.builderReach() + ScaffoldingSupport.BRIDGE_REACH_MARGIN;
		Optional<ScaffoldingSupport.EscapeStep> next = ScaffoldingSupport.nextEscapeStep(level, body,
			village.scaffolding, civ.builderReach());
		if (next.isEmpty()) {
			return false;
		}
		BlockPos pos = next.get().place();
		if (body.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) > reach * reach) {
			BlockPos stand = next.get().stand();
			sinceSwing = 0;
			return body.getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, SPEED);
		}
		body.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		sinceSwing++;
		if (sinceSwing == 1) {
			body.swing(InteractionHand.MAIN_HAND);
		}
		if (sinceSwing < Math.max(1, civ.swingTicks() / 2)) {
			return true;
		}
		sinceSwing = 0;
		if (ScaffoldingSupport.placeScaffolding(level, village, pos)) {
			civ.markDirty();
			return true;
		}
		return false;
	}

	private static boolean isElevated(ServerLevel level, CitizenEntity builder, Set<Pos> scaffolding) {
		BlockPos feet = builder.blockPosition();
		if (ScaffoldingSupport.isUpOnScaffolding(level, builder)
				&& (scaffolding.contains(Positions.toPos(feet)) || scaffolding.contains(Positions.toPos(feet.below())))) {
			return true;
		}
		for (Pos p : scaffolding) {
			double dx = builder.getX() - (p.x() + 0.5);
			double dz = builder.getZ() - (p.z() + 0.5);
			if (dx * dx + dz * dz <= ELEVATED_COLUMN_RADIUS_SQR) {
				if (level.getChunkSource().getChunkNow(p.x() >> 4, p.z() >> 4) == null) {
					continue;
				}
				BlockPos base = ScaffoldingSupport.columnBase(level, Positions.toBlockPos(p));
				int baseY = Math.min(base.getY(), ScaffoldingSupport.columnBaseY(scaffolding, p.x(), p.z()));
				if (builder.getBlockY() > baseY + 1) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean inTeardownRange(ServerLevel level, BlockPos targetPos, double reach) {
		if (ScaffoldingSupport.isUpOnScaffolding(level, body) || !body.onGround()) {
			return false;
		}
		double dx = body.getX() - (targetPos.getX() + 0.5);
		double dz = body.getZ() - (targetPos.getZ() + 0.5);
		if (dx * dx + dz * dz <= reach * reach) {
			return true;
		}
		BlockPos base = ScaffoldingSupport.columnBase(level, targetPos);
		double bx = body.getX() - (base.getX() + 0.5);
		double bz = body.getZ() - (base.getZ() + 0.5);
		return bx * bx + bz * bz <= reach * reach;
	}

	private Optional<BlockPos> findTeardownApproach(ServerLevel level, Village village, BlockPos targetPos,
			double reach) {
		BlockPos base = ScaffoldingSupport.columnBase(level, targetPos);
		int baseY = Math.min(base.getY(), ScaffoldingSupport.lowestBaseY(village.scaffolding));
		Optional<BlockPos> nearTarget = findGroundNear(level, targetPos, baseY, reach);
		if (nearTarget.isPresent()) {
			return nearTarget;
		}
		Optional<BlockPos> nearBase = findGroundNear(level, base, base.getY(), reach);
		if (nearBase.isPresent()) {
			return nearBase;
		}
		return ScaffoldingSupport.nearestGroundSpot(level, body, village.scaffolding);
	}

	private Optional<BlockPos> findDescentSpot(ServerLevel level, Village village) {
		Optional<BlockPos> ground = ScaffoldingSupport.nearestGroundSpot(level, body, village.scaffolding);
		if (ground.isPresent()) {
			return ground;
		}
		int minY = ScaffoldingSupport.lowestBaseY(village.scaffolding);
		for (Pos p : village.scaffolding) {
			if (p.y() <= minY + 1) {
				Optional<BlockPos> nearBase = findGroundNear(level, Positions.toBlockPos(p), p.y(), DESCENT_SEARCH_RADIUS);
				if (nearBase.isPresent()) {
					return nearBase;
				}
			}
		}
		if (village.centre != null) {
			return findGroundNear(level, Positions.toBlockPos(village.centre), village.centre.y(), DESCENT_SEARCH_RADIUS);
		}
		return Optional.empty();
	}

	private Optional<BlockPos> findGroundNear(ServerLevel level, BlockPos anchor, int groundY, double reach) {
		int maxRing = Math.max(1, (int) Math.floor(reach));
		for (int ring = 0; ring <= maxRing; ring++) {
			for (int dx = -ring; dx <= ring; dx++) {
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
						continue;
					}
					for (int dy = -2; dy <= 2; dy++) {
						BlockPos candidate = new BlockPos(anchor.getX() + dx, groundY + dy, anchor.getZ() + dz);
						if (level.getChunkSource().getChunkNow(candidate.getX() >> 4, candidate.getZ() >> 4) == null) {
							continue;
						}
						if (!level.getBlockState(candidate).is(Blocks.SCAFFOLDING)
								&& level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP)
								&& level.getBlockState(candidate).getCollisionShape(level, candidate).isEmpty()
								&& level.getBlockState(candidate.above()).getCollisionShape(level, candidate.above()).isEmpty()
								&& ScaffoldingSupport.reachesTarget(body.getNavigation().createPath(candidate, 1),
									candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5, 1.5)) {
							return Optional.of(candidate);
						}
					}
				}
			}
		}
		return Optional.empty();
	}
}
