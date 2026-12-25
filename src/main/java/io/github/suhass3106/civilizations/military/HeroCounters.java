package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.world.CivServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HeroCounters {
	public static final String COUNTER = "counter";
	public static final int SLOW_TICKS = 40;
	private static final int STRONG_ARMOUR = 15;
	private static final double STRONG_HEALTH = 40;
	private static final double PUSH = 0.3;

	private HeroCounters() {
	}

	public static boolean against(LivingEntity target) {
		return target instanceof Player && target.level() instanceof ServerLevel level
			&& PlaytestSwitch.PLAYER_COMBAT.value(CivServer.get(level.getServer()).state()).equals(COUNTER);
	}

	public static boolean isStrong(LivingEntity entity) {
		return entity.getArmorValue() >= STRONG_ARMOUR || entity.getMaxHealth() >= STRONG_HEALTH;
	}

	public static boolean hit(ServerLevel level, Mob soldier, LivingEntity target) {
		boolean blocked = target.isBlocking();
		boolean hurt = blocked ? hitWithAnAxe(level, soldier, target) : soldier.doHurtTarget(level, target);
		if (hurt && !blocked && isStrong(target)) {
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS), soldier);
			target.push(soldier.getLookAngle().multiply(PUSH, 0, PUSH));
			target.hurtMarked = true;
		}
		return hurt;
	}

	private static boolean hitWithAnAxe(ServerLevel level, Mob soldier, LivingEntity target) {
		ItemStack weapon = soldier.getMainHandItem();
		soldier.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
		boolean hurt = soldier.doHurtTarget(level, target);
		soldier.setItemSlot(EquipmentSlot.MAINHAND, weapon);
		return hurt;
	}
}
