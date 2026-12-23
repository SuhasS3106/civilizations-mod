package io.github.suhass3106.civilizations.citizen.goal;

import com.mojang.logging.LogUtils;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.NearPacer;
import io.github.suhass3106.civilizations.construction.StandFinder;
import io.github.suhass3106.civilizations.construction.TrapGuard;
import io.github.suhass3106.civilizations.construction.WayOut;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import org.slf4j.Logger;

public final class LeaveSiteGoal extends Goal {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final double SPEED = 0.6;
	private static final double ARRIVED_SQR = 1.2 * 1.2;
	private static final int RETRY_TICKS = 10;
	private static final int MAX_TICKS = 600;
	private static final int CLOSE_AFTER_TICKS = 200;
	private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS;
	private final CitizenEntity body;
	private final Deque<BlockPos> toOpen = new ArrayDeque<>();
	private int ticks;
	private int cooldown;
	private int swingTicks;

	public LeaveSiteGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return body.destination().isPresent();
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
		toOpen.clear();
		ticks = 0;
		cooldown = 0;
		swingTicks = 0;
		body.getNavigation().stop();
	}

	@Override
	public void tick() {
		Optional<BlockPos> destination = body.destination();
		if (destination.isEmpty()) {
			return;
		}
		BlockPos exit = destination.get();
		if (++ticks > MAX_TICKS || arrived(exit)) {
			body.getNavigation().stop();
			body.clearDestination();
			return;
		}
		ServerLevel level = (ServerLevel) body.level();
		while (!toOpen.isEmpty() && TrapGuard.passable(level, toOpen.peek(), level.getBlockState(toOpen.peek()))) {
			toOpen.poll();
		}
		if (!toOpen.isEmpty()) {
			open(level, toOpen.peek());
			return;
		}
		if (!body.getNavigation().isDone() || cooldown-- > 0) {
			return;
		}
		cooldown = RETRY_TICKS;
		Optional<Path> path = StandFinder.pathTo(body, exit);
		if (path.isPresent()) {
			body.getNavigation().moveTo(path.get(), SPEED);
			return;
		}
		List<BlockPos> blocks = WayOut.blocksToOpen(level, body.blockPosition(), exit);
		if (blocks.isEmpty()) {
			body.clearDestination();
			return;
		}
		toOpen.addAll(blocks);
		LOGGER.info("A citizen at {} opens {} blocks to walk to {}", body.blockPosition().toShortString(), blocks.size(),
			exit.toShortString());
	}

	private boolean arrived(BlockPos exit) {
		double dx = body.getX() - (exit.getX() + 0.5);
		double dz = body.getZ() - (exit.getZ() + 0.5);
		return dx * dx + dz * dz <= ARRIVED_SQR && Math.abs(body.getY() - exit.getY()) <= 2;
	}

	private void open(ServerLevel level, BlockPos block) {
		CivServer civ = CivServer.get(level.getServer());
		if (!StandFinder.reaches(body, block, civ.builderEyeReach())) {
			if (body.getNavigation().isDone() && cooldown-- <= 0) {
				cooldown = RETRY_TICKS;
				StandFinder.pathTowards(body, block).ifPresent(path -> body.getNavigation().moveTo(path, SPEED));
			}
			return;
		}
		body.getNavigation().stop();
		body.getLookControl().setLookAt(block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5);
		if (swingTicks++ == 0) {
			body.swing(InteractionHand.MAIN_HAND);
		}
		if (swingTicks < civ.swingTicks()) {
			return;
		}
		swingTicks = 0;
		toOpen.poll();
		body.village().ifPresent(village -> remove(level, civ, village, block));
	}

	private static void remove(ServerLevel level, CivServer civ, Village village, BlockPos block) {
		BlockState state = level.getBlockState(block);
		WorkItem close = new WorkItem(WorkKind.PLACE, Positions.toPos(block), BlockStrings.of(state),
			ConstructionPlanner.LABOUR_PER_ITEM);
		boolean planned = village.backlog.stream().anyMatch(item -> item.pos().equals(close.pos()));
		if (!planned) {
			village.backlog.add(close);
		}
		civ.siteClaims().computeIfAbsent(village.id, id -> new SiteClaims())
			.hold(close, level.getGameTime() + CLOSE_AFTER_TICKS);
		level.setBlock(block, Blocks.AIR.defaultBlockState(), SET_FLAGS);
		NearPacer.show(level, block, state, false);
		civ.markDirty();
	}
}
