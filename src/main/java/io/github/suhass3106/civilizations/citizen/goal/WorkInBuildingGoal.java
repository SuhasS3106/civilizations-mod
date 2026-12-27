package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.citizen.FarWalk;
import io.github.suhass3106.civilizations.citizen.WorkSpots;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

public final class WorkInBuildingGoal extends Goal {
	private static final double SPEED = 0.5;
	private static final double REACH_SQUARED = 2.0;
	private static final int MIN_STAY_TICKS = 200;
	private static final int MAX_STAY_TICKS = 600;
	private final CitizenEntity body;
	private BlockPos target;
	private int stayTicks;

	public WorkInBuildingGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		boolean worksInside = body.job() == Job.STAFF || body.job() == Job.GUNSMITH;
		return worksInside && body.activity() == Activity.WORK && building().isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		target = null;
		stayTicks = 0;
		pickSpot();
	}

	@Override
	public void stop() {
		target = null;
		stayTicks = 0;
		body.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (target == null) {
			pickSpot();
			if (target == null) {
				return;
			}
		}
		double distance = body.distanceToSqr(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
		if (distance > REACH_SQUARED) {
			if (body.getNavigation().isDone()) {
				BlockPos next = FarWalk.next(body, target);
				body.getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, SPEED);
			}
			return;
		}
		if (stayTicks > 0) {
			stayTicks--;
		} else {
			pickSpot();
		}
	}

	private void pickSpot() {
		Optional<Building> building = building();
		if (building.isEmpty()) {
			target = null;
			return;
		}
		List<BlockPos> spots = WorkSpots.spots((ServerLevel) body.level(), building.get(), body.job());
		if (spots.isEmpty()) {
			target = null;
			return;
		}
		List<BlockPos> choices = spots.size() > 1 && target != null
			? spots.stream().filter(p -> !p.equals(target)).toList()
			: spots;
		target = choices.get(body.getRandom().nextInt(choices.size()));
		stayTicks = MIN_STAY_TICKS + body.getRandom().nextInt(MAX_STAY_TICKS - MIN_STAY_TICKS + 1);
		body.getNavigation().stop();
	}

	private Optional<Building> building() {
		Optional<Citizen> citizen = body.record();
		if (citizen.isEmpty() || citizen.get().workplaceId == null) {
			return Optional.empty();
		}
		Integer workplaceId = citizen.get().workplaceId;
		return body.village().flatMap(v -> v.buildings.stream().filter(b -> b.id() == workplaceId).findFirst());
	}
}
