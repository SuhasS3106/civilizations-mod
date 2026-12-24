package io.github.suhass3106.civilizations.military.body;

import java.util.OptionalInt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SoldierBody extends Mob {
	private static final double FIST_DAMAGE = 3.0;
	private static final double STEP_HEIGHT = 1.0;
	private static final int KNOCKBACK_TICKS = 10;
	private static final double ARRIVED = 0.01;
	private static final float ARROW_SPEED = 1.6F;
	private static final double ARROW_RISE = 0.2;
	private static final double CHEST_HEIGHT = 1.0 / 3.0;

	private Vec3 place;
	private double speed;
	private int knockbackTicks;
	private OptionalInt kingdomId = OptionalInt.empty();

	public SoldierBody(EntityType<? extends SoldierBody> type, Level level) {
		super(type, level);
	}

	public OptionalInt kingdomId() {
		return kingdomId;
	}

	public void serve(int kingdom) {
		kingdomId = OptionalInt.of(kingdom);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.ATTACK_DAMAGE, FIST_DAMAGE)
			.add(Attributes.STEP_HEIGHT, STEP_HEIGHT);
	}

	public void walkTo(Vec3 target, double blocksEachTick) {
		place = target;
		speed = blocksEachTick;
	}

	public void face(Vec3 target) {
		float yaw = (float) (Mth.atan2(target.z - getZ(), target.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	public void hit(ServerLevel level, LivingEntity target) {
		face(target.position());
		swing(InteractionHand.MAIN_HAND);
		doHurtTarget(level, target);
	}

	public void shoot(ServerLevel level, LivingEntity target, double spread) {
		face(target.position());
		ItemStack ammunition = new ItemStack(Items.ARROW);
		SoldierArrow arrow = newArrow(level, ammunition);
		arrow.setBaseDamageFromMob(1.0F);
		double x = target.getX() - getX();
		double y = target.getY(CHEST_HEIGHT) - arrow.getY();
		double z = target.getZ() - getZ();
		double rise = Math.sqrt(x * x + z * z) * ARROW_RISE;
		Projectile.spawnProjectileUsingShoot(arrow, level, ammunition, x, y + rise, z, ARROW_SPEED, (float) spread);
		playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F);
	}

	protected SoldierArrow newArrow(ServerLevel level, ItemStack ammunition) {
		return new SoldierArrow(level, this, ammunition, getMainHandItem());
	}

	public void raiseShield(boolean raised) {
		if (raised) {
			startUsingItem(InteractionHand.OFF_HAND);
		} else {
			stopUsingItem();
		}
	}

	public boolean inKnockback() {
		return knockbackTicks > 0;
	}

	@Override
	public void knockback(double power, double x, double z, DamageSource source, float damage,
			boolean comesFromEffect) {
		super.knockback(power, x, z, source, damage, comesFromEffect);
		knockbackTicks = KNOCKBACK_TICKS;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (inKnockback()) {
			knockbackTicks--;
		} else if (place != null) {
			stepTowards(place);
		}
	}

	private void stepTowards(Vec3 target) {
		Vec3 way = new Vec3(target.x - getX(), 0, target.z - getZ());
		double distance = way.length();
		if (distance < ARRIVED) {
			setDeltaMovement(0, getDeltaMovement().y, 0);
			place = null;
			return;
		}
		Vec3 step = way.scale(Math.min(speed, distance) / distance);
		setDeltaMovement(step.x, getDeltaMovement().y, step.z);
		face(target);
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
