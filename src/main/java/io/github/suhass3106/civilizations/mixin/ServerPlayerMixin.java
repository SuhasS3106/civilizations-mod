package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.village.ReputationListeners;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "doCloseContainer", at = @At("HEAD"))
	private void civilizations$recordContainerClose(CallbackInfo callback) {
		ReputationListeners.onContainerClosed((ServerPlayer) (Object) this);
	}
}
