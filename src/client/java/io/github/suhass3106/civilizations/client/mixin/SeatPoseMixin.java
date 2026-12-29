package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.client.craft.SeatTurn;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidMobRenderer.class)
public abstract class SeatPoseMixin {
	@Inject(method = "extractHumanoidRenderState", at = @At("TAIL"))
	private static void civilizations$sitAsTheSeatSays(LivingEntity person, HumanoidRenderState state,
			float partialTick, ItemModelResolver items, CallbackInfo callback) {
		SeatTurn.apply(person, state, partialTick);
	}
}
