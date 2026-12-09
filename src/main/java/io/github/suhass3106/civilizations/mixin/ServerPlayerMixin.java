package io.github.suhass3106.civilizations.mixin;

import io.github.suhass3106.civilizations.village.ContainerWatcher;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "openMenu", at = @At("RETURN"))
	private void civilizations$recordMenuOpen(MenuProvider provider, CallbackInfoReturnable<OptionalInt> callback) {
		if (callback.getReturnValue().isPresent()) {
			ContainerWatcher.onMenuOpened((ServerPlayer) (Object) this);
		}
	}

	@Inject(method = "doCloseContainer", at = @At("HEAD"))
	private void civilizations$recordContainerClose(CallbackInfo callback) {
		ContainerWatcher.onMenuClosed((ServerPlayer) (Object) this);
	}
}
