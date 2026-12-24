package io.github.suhass3106.civilizations.mixin;

import net.minecraft.gametest.framework.GameTestInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameTestInstance.class)
public abstract class RetryFailedTestsMixin {
	@Unique
	private static final int ATTEMPTS = 3;

	@Inject(method = "maxAttempts", at = @At("RETURN"), cancellable = true)
	private void civilizationsGametest$retry(CallbackInfoReturnable<Integer> callback) {
		callback.setReturnValue(Math.max(ATTEMPTS, callback.getReturnValueI()));
	}
}
