package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.MessengerBodies;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

public final class CarryMessageGoal extends Goal {
	private static final double SPEED = 0.9;
	private static final double CLOSE = 3;
	private static final int INTERVAL = 20;

	private final CitizenEntity body;

	public CarryMessageGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return place().isPresent();
	}

	private Optional<BlockPos> place() {
		return body.level() instanceof ServerLevel level
			? MessengerBodies.place(level, body.villageId(), body.citizenId()) : Optional.empty();
	}

	@Override
	public void start() {
		if (body.isSleeping()) {
			body.stopSleeping();
		}
	}

	@Override
	public void stop() {
		body.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (body.tickCount % INTERVAL > 1) {
			return;
		}
		place().filter(place -> body.distanceToSqr(place.getX() + 0.5, body.getY(), place.getZ() + 0.5) > CLOSE * CLOSE)
			.ifPresent(place -> body.getNavigation().moveTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, SPEED));
	}
}
