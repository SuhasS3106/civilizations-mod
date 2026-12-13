package io.github.suhass3106.civilizations.mixin;

import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkMap.class)
public abstract class SkipWorldSaveMixin {
	@Inject(method = "saveAllChunks", at = @At("HEAD"), cancellable = true)
	private void civilizationsGametest$skipSave(boolean flush, CallbackInfo callback) {
		callback.cancel();
	}
}
