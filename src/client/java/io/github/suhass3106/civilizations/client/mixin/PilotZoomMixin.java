package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.client.craft.GunnerView;
import io.github.suhass3106.civilizations.client.craft.PilotSeat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class PilotZoomMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void civilizations$widenWithSpeed(boolean firstPerson, float strength, CallbackInfoReturnable<Float> info) {
		if ((Object) this == Minecraft.getInstance().player) {
			info.setReturnValue(info.getReturnValue() * PilotSeat.widerView(strength) * GunnerView.zoom());
		}
	}
}
