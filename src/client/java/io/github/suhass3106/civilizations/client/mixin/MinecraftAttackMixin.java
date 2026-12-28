package io.github.suhass3106.civilizations.client.mixin;

import io.github.suhass3106.civilizations.client.craft.CraftPrediction;
import io.github.suhass3106.civilizations.client.craft.RemoteCamera;
import io.github.suhass3106.civilizations.client.craft.SeatKeys;
import io.github.suhass3106.civilizations.client.gun.GunControls;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftAttackMixin {
	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void civilizations$fireGun(CallbackInfo info) {
		Minecraft client = (Minecraft) (Object) this;
		SeatKeys.tick(client);
		if (RemoteCamera.isOn()) {
			RemoteCamera.forgetClicks(client);
			return;
		}
		if (GunControls.active(client) && !CraftPrediction.isPilot(client)) {
			GunControls.fire(client);
		} else {
			CraftPrediction.fire(client);
		}
	}

	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void civilizations$pilotUsesNoItems(CallbackInfo info) {
		if (RemoteCamera.isOn() || CraftPrediction.isPilot((Minecraft) (Object) this)) {
			info.cancel();
		}
	}

	@Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
	private void civilizations$noDiggingWithGun(boolean down, CallbackInfo info) {
		Minecraft client = (Minecraft) (Object) this;
		if (RemoteCamera.isOn() || GunControls.active(client) || CraftPrediction.isPilot(client)) {
			client.gameMode.stopDestroyBlock();
			info.cancel();
		}
	}
}
