package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenTargets;
import io.github.suhass3106.civilizations.sim.Job;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AttackTargetGoal extends Goal {
	private static final double SPEED = 0.85;
	private static final int INTERVAL = 20;

	private final CitizenEntity body;
	private LivingEntity target;
	private int cooldown;

	public AttackTargetGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		target = body.job() == Job.GUARD ? null : CitizenTargets.findTargetPlayer(body).orElse(null);
		return target != null;
	}

	@Override
	public boolean canContinueToUse() {
		return body.job() != Job.GUARD && CitizenTargets.keepTarget(body, target);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		if (body.isSleeping()) {
			body.stopSleeping();
		}
		body.setTarget(target);
		body.setAggressive(true);
		body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_AXE));
		cooldown = 0;
	}

	@Override
	public void stop() {
		body.setTarget(null);
		body.setAggressive(false);
		target = null;
		body.getNavigation().stop();
		if (body.getMainHandItem().is(Items.STONE_AXE)) {
			body.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		}
	}

	@Override
	public void tick() {
		if (target == null || !(body.level() instanceof ServerLevel level)) {
			return;
		}
		body.getLookControl().setLookAt(target, 30.0F, 30.0F);
		cooldown = Math.max(0, cooldown - 1);
		double reach = body.getBbWidth() * 2.0 + target.getBbWidth() + 0.8;
		if (body.distanceToSqr(target) > reach * reach) {
			if (body.tickCount % 5 == 0 || body.getNavigation().isDone()) {
				body.getNavigation().moveTo(target, SPEED);
			}
			return;
		}
		body.getNavigation().stop();
		if (cooldown == 0) {
			body.swing(InteractionHand.MAIN_HAND);
			body.doHurtTarget(level, target);
			cooldown = INTERVAL;
		}
	}
}
