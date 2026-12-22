package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

public final class StayInVillageGoal extends Goal {
	private static final double SPEED = 0.6;
	private final CitizenEntity body;
	private BlockPos home;

	public StayInVillageGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return body.village().filter(this::outside).isPresent();
	}

	private boolean outside(Village village) {
		boolean railBuilder = village.citizens.stream()
			.anyMatch(c -> c.id == body.citizenId() && c.railBuilder());
		if (railBuilder) {
			return false;
		}
		double dx = body.getX() - village.centre.x();
		double dz = body.getZ() - village.centre.z();
		return Math.hypot(dx, dz) > village.buildRadius;
	}

	@Override
	public void start() {
		body.village().ifPresent(village -> home = SpawnSpots.onGround((ServerLevel) body.level(),
			Positions.toBlockPos(village.centre), body.getType()));
		move();
	}

	@Override
	public boolean canContinueToUse() {
		return !body.getNavigation().isDone() && canUse();
	}

	@Override
	public void tick() {
		if (body.getNavigation().isDone()) {
			move();
		}
	}

	private void move() {
		if (home != null) {
			body.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, SPEED);
		}
	}
}
