package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class SoldierArrow extends Arrow {
	public static final int LANDED_TICKS = 20;

	private final Vec3 start;
	private boolean recorded;

	public SoldierArrow(Level level, LivingEntity owner, ItemStack arrow, ItemStack weapon) {
		super(level, owner, arrow, weapon.isEmpty() ? null : weapon);
		start = position();
	}

	public boolean isFlying() {
		return isAlive() && !isInGround();
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		if (!recorded && level() instanceof ServerLevel level && result.getEntity() instanceof LivingEntity target) {
			recorded = true;
			CivServer.get(level.getServer()).hitRecorder().attack(WeaponClass.BOW, start.distanceTo(position()), target,
				() -> super.onHitEntity(result));
		} else {
			super.onHitEntity(result);
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		super.onHitBlock(result);
		if (!recorded && level() instanceof ServerLevel level) {
			recorded = true;
			CivServer.get(level.getServer()).hitRecorder().miss(level.getGameTime(), WeaponClass.BOW,
				start.distanceTo(position()));
		}
	}

	@Override
	protected void tickDespawn() {
		if (inGroundTime >= LANDED_TICKS) {
			discard();
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
