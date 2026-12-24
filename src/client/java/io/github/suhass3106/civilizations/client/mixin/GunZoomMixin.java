package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.military.gun.GunItem;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class GunZoomMixin {
	@Unique
	private static final float CIVILIZATIONS$AIM_ZOOM = 0.7F;

	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void civilizations$zoomWhileAiming(CallbackInfoReturnable<Float> info) {
		if (GunItem.isAimedBy((AbstractClientPlayer) (Object) this)) {
			info.setReturnValue(info.getReturnValue() * CIVILIZATIONS$AIM_ZOOM);
		}
	}
}
