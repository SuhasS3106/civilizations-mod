package io.github.suhass3106.civilizations.military.body;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SoldierArrow extends Arrow {
	public static final int LANDED_TICKS = 20;

	public SoldierArrow(Level level, LivingEntity owner, ItemStack arrow, ItemStack weapon) {
		super(level, owner, arrow, weapon.isEmpty() ? null : weapon);
	}

	public boolean isFlying() {
		return isAlive() && !isInGround();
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
