package io.github.suhass3106.civilizations.mixin;

import net.minecraft.gametest.framework.GameTestInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameTestInstance.class)
public abstract class RunManualTestsMixin {
	@Inject(method = "manualOnly", at = @At("HEAD"), cancellable = true)
	private void civilizationsGametest$runManualTests(CallbackInfoReturnable<Boolean> callback) {
		if (Boolean.getBoolean("civilizations.manualGameTests")) {
			callback.setReturnValue(false);
		}
	}
}
