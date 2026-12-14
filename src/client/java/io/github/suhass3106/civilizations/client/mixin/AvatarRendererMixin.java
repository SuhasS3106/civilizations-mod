package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.sim.rail.train.RiderMode;
import io.github.suhass3106.civilizations.train.TrainAnchor;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
		at = @At("TAIL"))
	private void civilizations$standInTrains(Avatar avatar, AvatarRenderState state, float partialTick,
			CallbackInfo callback) {
		if (avatar.getVehicle() instanceof TrainAnchor anchor && anchor.spot().mode() != RiderMode.SEATED) {
			state.isPassenger = false;
		}
	}
}
