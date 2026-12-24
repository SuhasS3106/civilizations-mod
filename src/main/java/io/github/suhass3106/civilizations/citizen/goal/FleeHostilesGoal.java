package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenTargets;
import io.github.suhass3106.civilizations.military.BodySides;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FleeHostilesGoal extends Goal {
	private static final double RANGE = 8.0;
	private static final double SOLDIER_RANGE = 16.0;
	private static final double SPRINT_RANGE = 4.0;
	private static final double WALK_SPEED = 0.6;
	private static final double SPRINT_SPEED = 0.8;
	private static final double FLEE_DISTANCE = 8.0;
	private static final double SIGHT_HEIGHT = 0.5;
	private final CitizenEntity body;
	private LivingEntity threat;

	public FleeHostilesGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		if (body.guardsNow()) {
			return false;
		}
		threat = CitizenTargets.findThreatPlayer(body)
			.<LivingEntity>map(player -> player)
			.or(this::nearestThreat)
			.orElse(null);
		return threat != null;
	}

	private Optional<Mob> nearestThreat() {
		return body.level().getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(SOLDIER_RANGE),
				e -> e.isAlive() && e.distanceTo(body) <= range(e) && visible(e)).stream()
			.min(Comparator.comparingDouble(e -> e.distanceToSqr(body)));
	}

	private double range(LivingEntity other) {
		if (other instanceof Enemy) {
			return RANGE;
		}
		return BodySides.fights(other) && body.level() instanceof ServerLevel level
			&& BodySides.enemies(CivServer.get(level.getServer()).state(), body, other) ? SOLDIER_RANGE : -1;
	}

	private boolean visible(LivingEntity other) {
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
		if (threat instanceof net.minecraft.server.level.ServerPlayer player) {
			return CitizenTargets.findThreatPlayer(body).filter(p -> p == player).isPresent();
		}
		return threat != null && !body.guardsNow() && threat.isAlive() && threat.distanceTo(body) <= range(threat) + 2;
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
