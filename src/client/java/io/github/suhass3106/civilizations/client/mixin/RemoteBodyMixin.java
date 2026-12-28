package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.client.craft.RemoteCamera;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class RemoteBodyMixin {
	@Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
	private void civilizations$holdBodyDuringRemoteView(CallbackInfo info) {
		if (RemoteCamera.isOn()) {
			info.cancel();
		}
	}

	@Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
	private void civilizations$skipPositionDuringRemoteView(CallbackInfo info) {
		if (RemoteCamera.isOn()) {
			info.cancel();
		}
	}
}
