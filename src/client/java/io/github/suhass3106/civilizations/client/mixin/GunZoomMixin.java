package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class GunZoomMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void civilizations$zoomWhileAiming(CallbackInfoReturnable<Float> info) {
		AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
		if (GunItem.isAimedBy(player)) {
			info.setReturnValue(info.getReturnValue() * GunParts.feel(player.getUseItem()).view());
		}
	}
}
