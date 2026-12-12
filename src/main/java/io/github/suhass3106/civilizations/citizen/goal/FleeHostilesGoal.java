package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FleeHostilesGoal extends Goal {
	private static final double RANGE = 8.0;
	private static final double SPRINT_RANGE = 4.0;
	private static final double WALK_SPEED = 0.6;
	private static final double SPRINT_SPEED = 0.8;
	private static final double FLEE_DISTANCE = 8.0;
	private static final double SIGHT_HEIGHT = 0.5;
	private final CitizenEntity body;
	private Mob threat;

	public FleeHostilesGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		threat = nearestThreat().orElse(null);
		return threat != null;
	}

	private Optional<Mob> nearestThreat() {
		return body.level().getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(RANGE),
				e -> e instanceof Enemy && e.isAlive() && e.distanceToSqr(body) <= RANGE * RANGE && visible(e)).stream()
			.min(Comparator.comparingDouble(e -> e.distanceToSqr(body)));
	}

	private boolean visible(Mob other) {
		Vec3 lift = new Vec3(0, SIGHT_HEIGHT, 0);
		ClipContext context = new ClipContext(body.position().add(lift), other.position().add(lift),
			ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body);
		return body.level().clip(context).getType() == HitResult.Type.MISS;
	}

	@Override
	public void start() {
		if (body.isSleeping()) {
			body.stopSleeping();
		}
		runAway();
	}

	@Override
	public boolean canContinueToUse() {
		return threat != null && threat.isAlive() && threat.distanceToSqr(body) <= (RANGE + 2) * (RANGE + 2);
	}

	@Override
	public void tick() {
		if (body.getNavigation().isDone()) {
			runAway();
		}
	}

	private void runAway() {
		double speed = threat.distanceToSqr(body) < SPRINT_RANGE * SPRINT_RANGE ? SPRINT_SPEED : WALK_SPEED;
		Vec3 target = DefaultRandomPos.getPosAway(body, 16, 7, threat.position());
		if (target == null) {
			Vec3 away = body.position().subtract(threat.position()).multiply(1, 0, 1).normalize()
				.scale(FLEE_DISTANCE);
			target = body.position().add(away);
		}
		body.getNavigation().moveTo(target.x, target.y, target.z, speed);
	}
}
