package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.client.gun.GunPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class GunArmMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void civilizations$pointGunAlongTheShot(HumanoidRenderState state, CallbackInfo info) {
		GunPose.pointGun((HumanoidModel<?>) (Object) this, state);
	}
}
