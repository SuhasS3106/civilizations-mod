package io.github.suhass3106.civilizations.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerDataStorage.class)
public abstract class SkipPlayerDataMixin {
	@Inject(method = "save", at = @At("HEAD"), cancellable = true)
	private void civilizationsGametest$skipSave(Player player, CallbackInfo callback) {
		callback.cancel();
	}
}
