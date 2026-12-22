package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.citizen.CitizenTargets;
import io.github.suhass3106.civilizations.sim.Job;
import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AttackTargetGoal extends Goal {
	private static final double SPEED = 0.85;
	private static final double BOW_RANGE_SQ = 16.0 * 16.0;
	private static final double BOW_STAND_OFF_SQ = 6.0 * 6.0;
	private static final int MELEE_INTERVAL = 20;
	private static final int BOW_INTERVAL = 25;

	private final CitizenEntity body;
	private LivingEntity target;
	private int cooldown;

	public AttackTargetGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		Optional<? extends LivingEntity> found = CitizenTargets.findTargetPlayer(body);
		if (found.isEmpty() && body.job() == Job.GUARD && body.activity() == Activity.WORK) {
			found = CitizenTargets.findMonster(body);
		}
		if (found.isEmpty()) {
			return false;
		}
		target = found.get();
		return true;
	}

	@Override
	public boolean canContinueToUse() {
		if (!CitizenTargets.keepTarget(body, target)) {
			return false;
		}
		return target instanceof net.minecraft.server.level.ServerPlayer || body.activity() == Activity.WORK;
	}

	@Override
	public void start() {
		if (body.isSleeping()) {
			body.stopSleeping();
		}
		body.setTarget(target);
		body.setAggressive(true);
		if (body.job() != Job.GUARD) {
			body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_AXE));
		}
		cooldown = 0;
	}

	@Override
	public void stop() {
		body.setTarget(null);
		body.setAggressive(false);
		target = null;
		body.getNavigation().stop();
		if (body.job() != Job.GUARD) {
			body.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
	}

	@Override
	public void tick() {
		if (target == null || !(body.level() instanceof ServerLevel level)) {
			return;
		}
		body.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (cooldown > 0) {
			cooldown--;
		}
		double distSq = body.distanceToSqr(target);
		if (body.job() == Job.GUARD && CitizenTargets.hasBow(body)) {
			shoot(level, distSq);
			return;
		}
		double reach = body.getBbWidth() * 2.0 + target.getBbWidth() + 0.8;
		if (distSq <= reach * reach) {
			body.getNavigation().stop();
			if (cooldown <= 0) {
				body.swing(InteractionHand.MAIN_HAND);
				body.doHurtTarget(level, target);
				cooldown = MELEE_INTERVAL;
			}
		} else {
			body.getNavigation().moveTo(target, SPEED);
		}
	}

	private void shoot(ServerLevel level, double distSq) {
		if (distSq <= BOW_RANGE_SQ && body.hasLineOfSight(target)) {
			if (distSq <= BOW_STAND_OFF_SQ) {
				body.getNavigation().stop();
			} else {
				body.getNavigation().moveTo(target, SPEED);
			}
			if (cooldown <= 0) {
				Arrow arrow = new Arrow(level, body, new ItemStack(Items.ARROW), null);
				double dx = target.getX() - body.getX();
				double dy = target.getY(0.33) - arrow.getY();
				double dz = target.getZ() - body.getZ();
				double horiz = Math.sqrt(dx * dx + dz * dz);
				arrow.shoot(dx, dy + horiz * 0.2, dz, 1.6F, 4.0F);
				body.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F);
				body.swing(InteractionHand.MAIN_HAND);
				level.addFreshEntity(arrow);
				cooldown = BOW_INTERVAL;
			}
		} else {
			body.getNavigation().moveTo(target, SPEED);
		}
	}
}
