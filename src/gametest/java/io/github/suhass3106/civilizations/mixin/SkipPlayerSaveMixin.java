package io.github.suhass3106.civilizations.mixin;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class SkipPlayerSaveMixin {
	@Inject(method = "autoSave", at = @At("HEAD"), cancellable = true)
	private void civilizationsGametest$skipAutoSave(CallbackInfo callback) {
		callback.cancel();
	}
}
