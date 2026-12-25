package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.sim.military.Fatigue;
import io.github.suhass3106.civilizations.village.SleepRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
	private float civilizations$tiredPlayersHealSlowly(float amount) {
		boolean tired = (Object) this instanceof ServerPlayer player && SleepRules.stage(player) >= Fatigue.SLOW_HEALING;
		return tired ? (float) (amount * Fatigue.HEALING) : amount;
	}
}
