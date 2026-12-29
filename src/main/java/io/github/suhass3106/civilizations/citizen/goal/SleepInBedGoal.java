package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenBeds;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.citizen.FarWalk;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;

public final class SleepInBedGoal extends Goal {
	private static final double SPEED = 0.6;
	private static final double REACH_SQUARED = 4.0;
	private static final double HOMELESS_RADIUS = 8.0;
	private static final int BED_CHECK_TICKS = 100;
	private final CitizenEntity body;
	private Optional<BlockPos> bed = Optional.empty();
	private long nextBedCheck;

	public SleepInBedGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return body.activity() == Activity.SLEEP && !body.startled();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		findBed();
	}

	private void findBed() {
		nextBedCheck = body.level().getGameTime() + BED_CHECK_TICKS;
		bed = body.record().flatMap(record -> body.village()
			.flatMap(village -> CitizenBeds.bed((ServerLevel) body.level(), village, record)));
	}

	@Override
	public void tick() {
		if (body.level().getGameTime() >= nextBedCheck) {
			findBed();
		}
		bed = bed.filter(pos -> body.level().getBlockState(pos).is(BlockTags.BEDS));
		if (body.isSleeping() && !body.getSleepingPos().equals(bed)) {
			body.stopSleeping();
		}
		if (bed.isPresent()) {
			goToBed(bed.get());
		} else {
			body.village().ifPresent(this::stayNearCentre);
		}
	}

	private void goToBed(BlockPos pos) {
		if (body.isSleeping()) {
			return;
		}
		if (body.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) <= REACH_SQUARED) {
			body.getNavigation().stop();
			body.startSleeping(pos);
		} else if (body.getNavigation().isDone()) {
			BlockPos next = FarWalk.next(body, pos);
			body.getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, SPEED);
		}
	}

	private void stayNearCentre(Village village) {
		double distance = Math.hypot(body.getX() - village.centre.x(), body.getZ() - village.centre.z());
		if (distance > HOMELESS_RADIUS && body.getNavigation().isDone()) {
			BlockPos spot = FarWalk.next(body, SpawnSpots.onGround((ServerLevel) body.level(),
				Positions.toBlockPos(village.centre), body.getType()));
			body.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, SPEED);
		}
	}

	@Override
	public void stop() {
		if (body.isSleeping()) {
			body.stopSleeping();
		}
		bed = Optional.empty();
	}
}
