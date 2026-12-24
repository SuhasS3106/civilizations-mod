package io.github.suhass3106.civilizations.military.bench;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.military.bench.TickSections.Section;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

final class BenchCitizen extends CitizenEntity implements BenchFighter {
	private static final double WALK_SPEED = 0.85;
	private static final double NEAR = 0.5;
	private static final float ARROW_SPEED = 1.6F;
	private static final double ARROW_RISE = 0.2;
	private static final double AIM_HEIGHT = 0.33;
	private static final float ARROW_SPREAD = 6.0F;

	private final TickSections sections;
	private final AttackLog log;
	private boolean leaving;

	BenchCitizen(ServerLevel level, BenchPlace place, TickSections sections, AttackLog log) {
		super(CivEntities.CITIZEN, level);
		this.sections = sections;
		this.log = log;
		BenchEquipment.equip(this, place);
	}

	@Override
	public void remove(Entity.RemovalReason reason) {
		if (leaving || reason != Entity.RemovalReason.DISCARDED) {
			super.remove(reason);
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
	}

	@Override
	public void tick() {
		sections.time(Section.MOVEMENT, super::tick);
	}

	@Override
	public LivingEntity body() {
		return this;
	}

	@Override
	public void goTo(Vec3 place) {
		if (getNavigation().isDone() && position().distanceTo(place) > NEAR) {
			getNavigation().moveTo(place.x, place.y, place.z, WALK_SPEED);
		}
	}

	@Override
	public void guard(boolean raised) {
		if (raised && !isUsingItem()) {
			startUsingItem(InteractionHand.OFF_HAND);
		} else if (!raised) {
			stopUsingItem();
		}
	}

	@Override
	public void shootAt(ServerLevel level, LivingEntity target) {
		BenchArrow arrow = new BenchArrow(level, this, new ItemStack(Items.ARROW), sections, log);
		double dx = target.getX() - getX();
		double dz = target.getZ() - getZ();
		double dy = target.getY(AIM_HEIGHT) - arrow.getY();
		arrow.shoot(dx, dy + Math.hypot(dx, dz) * ARROW_RISE, dz, ARROW_SPEED, ARROW_SPREAD);
		level.addFreshEntity(arrow);
	}

	@Override
	public void strike(ServerLevel level, LivingEntity target) {
		swing(InteractionHand.MAIN_HAND);
		log.attack("SWORD", distanceTo(target), target, () -> doHurtTarget(level, target));
	}

	@Override
	public void leave() {
		leaving = true;
		discard();
	}
}
